package org.uz.repository;

import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Service;
import org.uz.model.Rule;

import org.uz.enums.RuleCategory;
import org.uz.enums.Status;

import java.util.List;

@Service
public interface RuleRepository extends CrudRepository<Rule,Integer> {
    List<Rule> findByIdInAndStatus(List<Integer> ids, Status status);

    List<Rule> findByCategoryAndStatus(RuleCategory category, Status status);
}
