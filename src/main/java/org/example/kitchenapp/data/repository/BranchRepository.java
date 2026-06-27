package org.example.kitchenapp.data.repository;

import org.example.kitchenapp.data.model.Branch;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface   BranchRepository extends JpaRepository<Branch, UUID> {
}
