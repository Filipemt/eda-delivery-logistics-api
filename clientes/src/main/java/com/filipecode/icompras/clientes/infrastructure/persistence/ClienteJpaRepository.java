package com.filipecode.icompras.clientes.infrastructure.persistence;

import com.filipecode.icompras.clientes.domain.Cpf;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ClienteJpaRepository extends JpaRepository<ClienteJpaEntity, Long>, JpaSpecificationExecutor<ClienteJpaEntity> {

    Optional<ClienteJpaEntity> findByCodigoAndAtivoTrue(Long codigo);

    boolean existsByCpf(Cpf cpf);
}
