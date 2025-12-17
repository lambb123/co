package com.example.db_sync_system.repo.oracle;
import com.example.db_sync_system.entity.Question;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface OracleQuestionRepository extends JpaRepository<Question, String> {}