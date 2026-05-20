package com.omnistock.shared.repository;

import com.omnistock.shared.domain.Outlet;
import com.omnistock.shared.domain.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {

    Optional<User> findByEmail(String email);

    Optional<User> findByEmailAndIsActiveTrue(String email);

    List<User> findAllByOutletsContaining(Outlet outlet);

    boolean existsByEmail(String email);
}
