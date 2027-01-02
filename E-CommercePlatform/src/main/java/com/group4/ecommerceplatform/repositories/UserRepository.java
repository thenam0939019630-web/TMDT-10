package com.group4.ecommerceplatform.repositories;

import com.group4.ecommerceplatform.entities.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Integer> {
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select u from User u where u.id = :id")
    Optional<User> findByIdForUpdate(@org.springframework.data.repository.query.Param("id") Integer id);
    default Optional<User> lockAccount(int id){return findByIdForUpdate(id);}
    Optional<User> findByEmailIgnoreCase(String email);
    Optional<User> findByEmail(String email);
    boolean existsByIdAndRoleAndIsActiveTrueAndSessionVersion(Integer id, String role, long version);
    @org.springframework.data.jpa.repository.Query("""
        select u from User u where u.role <> 'STAFF' and
        (lower(u.fullName) like lower(concat('%',:q,'%')) or lower(u.email) like lower(concat('%',:q,'%')))
        """)
    Page<User> nonStaff(@org.springframework.data.repository.query.Param("q") String q, Pageable pageable);
}
