package com.example.claims.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.claims.model.Claim;

public interface ClaimRepository extends JpaRepository<Claim, Long> {

}