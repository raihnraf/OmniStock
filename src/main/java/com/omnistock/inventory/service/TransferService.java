package com.omnistock.inventory.service;

import com.omnistock.inventory.domain.Item;
import com.omnistock.inventory.domain.StockTransfer;
import com.omnistock.inventory.domain.TransferLineItem;
import com.omnistock.inventory.domain.TransferStatus;
import com.omnistock.inventory.dto.StockMovementRequest;
import com.omnistock.inventory.dto.TransferLineItemRequest;
import com.omnistock.inventory.dto.TransferLineItemResponse;
import com.omnistock.inventory.dto.TransferRequest;
import com.omnistock.inventory.dto.TransferResponse;
import com.omnistock.inventory.mapper.TransferMapper;
import com.omnistock.inventory.repository.ItemRepository;
import com.omnistock.inventory.repository.StockTransferRepository;
import com.omnistock.inventory.repository.TransferLineItemRepository;
import com.omnistock.inventory.domain.MovementType;
import com.omnistock.shared.domain.Outlet;
import com.omnistock.shared.exception.OutletNotFoundException;
import com.omnistock.shared.repository.OutletRepository;
import com.omnistock.shared.service.BusinessNumberGenerator;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
public class TransferService {

    private final StockTransferRepository stockTransferRepository;
    private final TransferLineItemRepository transferLineItemRepository;
    private final ItemRepository itemRepository;
    private final OutletRepository outletRepository;
    private final StockMovementService stockMovementService;
    private final TransferMapper transferMapper;
    private final BusinessNumberGenerator businessNumberGenerator;

    public TransferService(StockTransferRepository stockTransferRepository,
                           TransferLineItemRepository transferLineItemRepository,
                           ItemRepository itemRepository,
                           OutletRepository outletRepository,
                           StockMovementService stockMovementService,
                           TransferMapper transferMapper,
                           BusinessNumberGenerator businessNumberGenerator) {
        this.stockTransferRepository = stockTransferRepository;
        this.transferLineItemRepository = transferLineItemRepository;
        this.itemRepository = itemRepository;
        this.outletRepository = outletRepository;
        this.stockMovementService = stockMovementService;
        this.transferMapper = transferMapper;
        this.businessNumberGenerator = businessNumberGenerator;
    }

    @Transactional
    public TransferResponse createTransfer(UUID sourceOutletId, TransferRequest request) {
        Outlet source = outletRepository.findById(sourceOutletId)
                .orElseThrow(() -> new OutletNotFoundException(sourceOutletId));
        Outlet destination = outletRepository.findById(request.destinationOutletId())
                .orElseThrow(() -> new OutletNotFoundException(request.destinationOutletId()));

        if (source.getId().equals(destination.getId())) {
            throw new IllegalArgumentException("Source and destination outlets must be different");
        }

        String transferNumber = generateTransferNumber();
        StockTransfer transfer = StockTransfer.create(transferNumber, source, destination, null);

        for (TransferLineItemRequest lineReq : request.lineItems()) {
            Item item = itemRepository.findById(lineReq.itemId())
                    .orElseThrow(() -> new IllegalArgumentException("Item not found: " + lineReq.itemId()));

            BigDecimal balance = stockMovementService.getBalance(item.getId()).balance();
            if (balance.compareTo(lineReq.quantity()) < 0) {
                throw new IllegalArgumentException("Insufficient stock for item " + item.getName()
                        + ": available=" + balance + ", requested=" + lineReq.quantity());
            }

            TransferLineItem lineItem = TransferLineItem.create(transfer, item, lineReq.quantity());
            transfer.addLineItem(lineItem);
        }

        transfer = stockTransferRepository.save(transfer);
        return toTransferResponse(transfer);
    }

    @Transactional
    public TransferResponse dispatchTransfer(UUID transferId) {
        StockTransfer transfer = stockTransferRepository.findById(transferId)
                .orElseThrow(() -> new IllegalArgumentException("Transfer not found: " + transferId));

        if (transfer.getStatus() != TransferStatus.PENDING) {
            throw new IllegalStateException("Can only dispatch PENDING transfers, current: " + transfer.getStatus());
        }

        transfer.dispatch(null);

        for (TransferLineItem lineItem : transfer.getLineItems()) {
            var movementRequest = new StockMovementRequest(
                    MovementType.TRANSFER,
                    lineItem.getQuantity().negate(),
                    null,
                    "Transfer out: " + transfer.getTransferNumber(),
                    transferId,
                    "TRANSFER"
            );
            stockMovementService.recordMovement(lineItem.getItem().getId(), movementRequest);
        }

        transfer = stockTransferRepository.save(transfer);
        return toTransferResponse(transfer);
    }

    @Transactional
    public TransferResponse receiveTransfer(UUID transferId, List<UUID> lineItemIds) {
        StockTransfer transfer = stockTransferRepository.findById(transferId)
                .orElseThrow(() -> new IllegalArgumentException("Transfer not found: " + transferId));

        if (transfer.getStatus() != TransferStatus.DISPATCHED) {
            throw new IllegalStateException("Can only receive DISPATCHED transfers, current: " + transfer.getStatus());
        }

        for (UUID lineItemId : lineItemIds) {
            TransferLineItem lineItem = transferLineItemRepository.findById(lineItemId)
                    .orElseThrow(() -> new IllegalArgumentException("Line item not found: " + lineItemId));

            lineItem.markReceived(lineItem.getQuantity(), lineItem.getUnitCost());

            var movementRequest = new StockMovementRequest(
                    MovementType.TRANSFER,
                    lineItem.getReceivedQuantity(),
                    lineItem.getUnitCost(),
                    "Transfer in: " + transfer.getTransferNumber(),
                    transferId,
                    "TRANSFER"
            );
            stockMovementService.recordMovement(lineItem.getItem().getId(), movementRequest);
        }

        boolean allReceived = transfer.getLineItems().stream()
                .allMatch(li -> li.getReceivedQuantity().compareTo(li.getQuantity()) >= 0);

        if (allReceived) {
            transfer.receive(null);
        }

        transfer = stockTransferRepository.save(transfer);
        return toTransferResponse(transfer);
    }

    @Transactional
    public TransferResponse cancelTransfer(UUID transferId) {
        StockTransfer transfer = stockTransferRepository.findById(transferId)
                .orElseThrow(() -> new IllegalArgumentException("Transfer not found: " + transferId));

        if (transfer.getStatus() == TransferStatus.RECEIVED || transfer.getStatus() == TransferStatus.CANCELLED) {
            throw new IllegalStateException("Cannot cancel transfer in status: " + transfer.getStatus());
        }

        boolean wasDispatched = transfer.getStatus() == TransferStatus.DISPATCHED;
        transfer.cancel(null);

        if (wasDispatched) {
            for (TransferLineItem lineItem : transfer.getLineItems()) {
                var movementRequest = new StockMovementRequest(
                        MovementType.TRANSFER,
                        lineItem.getQuantity(),
                        null,
                        "Transfer cancelled: " + transfer.getTransferNumber(),
                        transferId,
                        "TRANSFER"
                );
                stockMovementService.recordMovement(lineItem.getItem().getId(), movementRequest);
            }
        }

        transfer = stockTransferRepository.save(transfer);
        return toTransferResponse(transfer);
    }

    @Transactional(readOnly = true)
    public List<TransferResponse> getInTransitTransfers(UUID outletId) {
        PageRequest pageRequest = PageRequest.of(0, 100, Sort.by("createdAt").descending());
        List<StockTransfer> asSource = stockTransferRepository
                .findBySourceOutletIdAndStatusOrderByCreatedAtDesc(outletId, TransferStatus.DISPATCHED, pageRequest)
                .getContent();
        List<StockTransfer> asDest = stockTransferRepository
                .findByDestinationOutletIdAndStatusOrderByCreatedAtDesc(outletId, TransferStatus.DISPATCHED, pageRequest)
                .getContent();

        java.util.Set<UUID> seenIds = new java.util.HashSet<>();
        return java.util.stream.Stream.concat(asSource.stream(), asDest.stream())
                .filter(t -> seenIds.add(t.getId()))
                .map(this::toTransferResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public Page<TransferResponse> listTransfers(UUID outletId, String direction, int page, int size) {
        PageRequest pageRequest = PageRequest.of(page, size, Sort.by("createdAt").descending());
        Page<StockTransfer> transfers = "sent".equalsIgnoreCase(direction)
                ? stockTransferRepository.findBySourceOutletIdOrderByCreatedAtDesc(outletId, pageRequest)
                : stockTransferRepository.findByDestinationOutletIdOrderByCreatedAtDesc(outletId, pageRequest);

        return transfers.map(this::toTransferResponse);
    }

    @Transactional(readOnly = true)
    public TransferResponse getTransfer(UUID transferId) {
        StockTransfer transfer = stockTransferRepository.findById(transferId)
                .orElseThrow(() -> new IllegalArgumentException("Transfer not found: " + transferId));
        return toTransferResponse(transfer);
    }

    @Transactional(readOnly = true)
    public List<TransferLineItemResponse> getTransferLineItems(UUID transferId) {
        return transferLineItemRepository.findByTransferId(transferId).stream()
                .map(transferMapper::toResponse)
                .toList();
    }

    private String generateTransferNumber() {
        return businessNumberGenerator.generate("TRF");
    }

    private TransferResponse toTransferResponse(StockTransfer transfer) {
        BigDecimal total = transfer.getLineItems().stream()
                .map(TransferLineItem::getQuantity)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new TransferResponse(
                transfer.getId(),
                transfer.getTransferNumber(),
                transfer.getSourceOutlet().getName(),
                transfer.getDestinationOutlet().getName(),
                transfer.getStatus(),
                transfer.getLineItems().size(),
                total,
                transfer.getCreatedAt(),
                transfer.getDispatchedAt(),
                transfer.getReceivedAt()
        );
    }
}
