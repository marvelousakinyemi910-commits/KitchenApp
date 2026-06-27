package org.example.kitchenapp.data.repository;

import org.example.kitchenapp.data.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {
}
