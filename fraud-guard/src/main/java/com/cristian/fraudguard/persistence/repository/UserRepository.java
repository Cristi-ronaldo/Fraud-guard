package com.cristian.fraudguard.persistence.repository;

import com.cristian.fraudguard.persistence.entity.UserEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<UserEntity, String> {
}
