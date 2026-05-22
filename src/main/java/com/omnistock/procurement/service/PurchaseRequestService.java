package com.omnistock.procurement.service;

import com.omnistock.procurement.domain.PRStatus;
import com.omnistock.procurement.domain.PurchaseRequest;
import com.omnistock.procurement.domain.PurchaseRequestLineItem;
import com.omnistock.procurement.dto.PurchaseRequestLineItemRequest;
import com.omnistock.procurement.dto.PurchaseRequestLineItemResponse;
import com.omnistock.procurement.dto.PurchaseRequestRequest;
import com.omnistock.procurement.dto.PurchaseRequestResponse;
import com.omnistock.procurement.mapper.PurchaseRequestMapper;
import com.omnistock.procurement.repository.PurchaseRequestLineItemRepository;
import com.omnistock.procurement.repository.PurchaseRequestRepository;
import com.omnistock.procurement.repository.SupplierRepository;
import com.omnistock.shared.domain.AuditActionType;
import com.omnistock.shared.domain.AuditRecord;
import com.omnistock.shared.domain.User;
import com.omnistock.shared.repository.AuditRecordRepository;
import com.omnistock.shared.repository.UserRepository;
import com.omnistock.shared.service.BusinessNumberGenerator;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class PurchaseRequestService {

    private final PurchaseRequestRepository purchaseRequestRepository;
    private final PurchaseRequestLineItemRepository purchaseRequestLineItemRepository;
    private final SupplierRepository supplierRepository;
    private final AuditRecordRepository auditRecordRepository;
    private final UserRepository userRepository;
    private final PurchaseRequestMapper purchaseRequestMapper;
    private final BusinessNumberGenerator businessNumberGenerator;

    public PurchaseRequestService(PurchaseRequestRepository purchaseRequestRepository,
                                  PurchaseRequestLineItemRepository purchaseRequestLineItemRepository,
                                  SupplierRepository supplierRepository,
                                  AuditRecordRepository auditRecordRepository,
                                  UserRepository userRepository,
                                  PurchaseRequestMapper purchaseRequestMapper,
                                  BusinessNumberGenerator businessNumberGenerator) {
        this.purchaseRequestRepository = purchaseRequestRepository;
        this.purchaseRequestLineItemRepository = purchaseRequestLineItemRepository;
        this.supplierRepository = supplierRepository;
        this.auditRecordRepository = auditRecordRepository;
        this.userRepository = userRepository;
        this.purchaseRequestMapper = purchaseRequestMapper;
        this.businessNumberGenerator = businessNumberGenerator;
    }

    @Transactional
    public PurchaseRequestResponse createPurchaseRequest(PurchaseRequestRequest request) {
        // Validate preferred supplier exists
        supplierRepository.findById(request.preferredSupplierId())
                .orElseThrow(() -> new IllegalArgumentException("Supplier not found: " + request.preferredSupplierId()));

        // Generate PR number
        String prNumber = generatePRNumber();

        // Get requester from security context
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        UUID requesterId = getCurrentUserId();

        // Create PR
        PurchaseRequest pr = PurchaseRequest.create(
                prNumber,
                request.outletId(),
                requesterId,
                request.preferredSupplierId(),
                request.notes()
        );
        pr = purchaseRequestRepository.save(pr);

        // Create line items
        if (request.lineItems() != null) {
            for (PurchaseRequestLineItemRequest lineItemReq : request.lineItems()) {
                PurchaseRequestLineItem lineItem = PurchaseRequestLineItem.create(
                        pr.getId(),
                        lineItemReq.itemId(),
                        lineItemReq.requestedQuantity(),
                        lineItemReq.estimatedPrice(),
                        lineItemReq.purchaseUnit()
                );
                purchaseRequestLineItemRepository.save(lineItem);
            }
        }

        createAudit(AuditActionType.PR_CREATE, "PurchaseRequest", pr.getId());

        return toResponseWithDetails(pr);
    }

    @Transactional
    public PurchaseRequestResponse submitPurchaseRequest(UUID prId) {
        PurchaseRequest pr = purchaseRequestRepository.findById(prId)
                .orElseThrow(() -> new IllegalArgumentException("Purchase request not found: " + prId));

        if (pr.getStatus() != PRStatus.DRAFT) {
            throw new IllegalStateException("Can only submit DRAFT purchase requests. Current status: " + pr.getStatus());
        }

        pr.submit();
        pr = purchaseRequestRepository.save(pr);

        createAudit(AuditActionType.UPDATE, "PurchaseRequest", pr.getId());

        return toResponseWithDetails(pr);
    }

    @Transactional
    public PurchaseRequestResponse approvePurchaseRequest(UUID prId) {
        PurchaseRequest pr = purchaseRequestRepository.findById(prId)
                .orElseThrow(() -> new IllegalArgumentException("Purchase request not found: " + prId));

        if (pr.getStatus() != PRStatus.SUBMITTED) {
            throw new IllegalStateException("Can only approve SUBMITTED purchase requests. Current status: " + pr.getStatus());
        }

        pr.approve();
        pr = purchaseRequestRepository.save(pr);

        createAudit(AuditActionType.PR_APPROVE, "PurchaseRequest", pr.getId());

        return toResponseWithDetails(pr);
    }

    @Transactional
    public PurchaseRequestResponse rejectPurchaseRequest(UUID prId, String reason) {
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("Rejection reason is required");
        }

        PurchaseRequest pr = purchaseRequestRepository.findById(prId)
                .orElseThrow(() -> new IllegalArgumentException("Purchase request not found: " + prId));

        if (pr.getStatus() != PRStatus.SUBMITTED) {
            throw new IllegalStateException("Can only reject SUBMITTED purchase requests. Current status: " + pr.getStatus());
        }

        pr.reject(reason);
        pr = purchaseRequestRepository.save(pr);

        createAudit(AuditActionType.PR_REJECT, "PurchaseRequest", pr.getId());

        return toResponseWithDetails(pr);
    }

    @Transactional(readOnly = true)
    public PurchaseRequestResponse getPurchaseRequest(UUID prId) {
        PurchaseRequest pr = purchaseRequestRepository.findById(prId)
                .orElseThrow(() -> new IllegalArgumentException("Purchase request not found: " + prId));
        return toResponseWithDetails(pr);
    }

    @Transactional(readOnly = true)
    public Page<PurchaseRequestResponse> listPurchaseRequestsByOutlet(UUID outletId, Pageable pageable) {
        return purchaseRequestRepository.findByOutletIdOrderByCreatedAtDesc(outletId, pageable)
                .map(this::toResponseWithDetails);
    }

    @Transactional(readOnly = true)
    public Page<PurchaseRequestResponse> listPurchaseRequestsByStatus(PRStatus status, Pageable pageable) {
        return purchaseRequestRepository.findByStatus(status, pageable)
                .map(this::toResponseWithDetails);
    }

    @Transactional(readOnly = true)
    public List<PurchaseRequestLineItemResponse> getPurchaseRequestLineItems(UUID prId) {
        return purchaseRequestLineItemRepository.findByPurchaseRequestId(prId).stream()
                .map(purchaseRequestMapper::toLineItemResponse)
                .toList();
    }

    private String generatePRNumber() {
        return businessNumberGenerator.generate("PR");
    }

    private PurchaseRequestResponse toResponseWithDetails(PurchaseRequest pr) {
        PurchaseRequestResponse response = purchaseRequestMapper.toResponse(pr);

        // Enrich with requester name
        String requesterName = null;
        Optional<User> requester = userRepository.findById(pr.getRequesterId());
        if (requester.isPresent()) {
            requesterName = requester.get().getFullName();
        }

        // Enrich with supplier name
        String supplierName = null;
        supplierName = supplierRepository.findById(pr.getPreferredSupplierId())
                .map(s -> s.getName())
                .orElse(null);

        // Count line items
        int lineItemCount = purchaseRequestLineItemRepository.findByPurchaseRequestId(pr.getId()).size();

        return new PurchaseRequestResponse(
                response.id(),
                response.prNumber(),
                response.outletId(),
                response.requesterId(),
                requesterName,
                response.preferredSupplierId(),
                supplierName,
                response.status(),
                response.rejectionReason(),
                response.notes(),
                response.createdAt(),
                response.updatedAt(),
                response.submittedAt(),
                response.approvedAt(),
                lineItemCount
        );
    }

    private UUID getCurrentUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof User user) {
            return user.getId();
        }
        // Fallback: look up by username
        if (auth != null && auth.getName() != null) {
            return userRepository.findByEmail(auth.getName())
                    .map(User::getId)
                    .orElse(null);
        }
        return null;
    }

    private void createAudit(AuditActionType actionType, String entityType, UUID entityId) {
        AuditRecord audit = AuditRecord.create(null, actionType, entityType, entityId);
        auditRecordRepository.save(audit);
    }
}
