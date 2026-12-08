package com.example.kindergarten.repository;

import com.example.kindergarten.domain.Kindergarten;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface KindergartenRepository extends JpaRepository<Kindergarten, UUID> {
}
