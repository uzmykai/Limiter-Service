package org.uz.repository;

import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Service;
import org.uz.model.ClientRule;
import org.uz.enums.Status;

import java.util.List;

@Service
public interface ClientRuleRepository extends CrudRepository<ClientRule, Integer> {
    List<ClientRule> findByClientIdInAndStatus(List<Integer> clientIds, Status status);
}
