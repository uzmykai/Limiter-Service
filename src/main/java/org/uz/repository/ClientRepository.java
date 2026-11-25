package org.uz.repository;

import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Service;
import java.util.List;
import org.uz.model.Client;

@Service
public interface ClientRepository extends CrudRepository<Client,Integer> {

    public List<Client> findByIpAddress(String ipAddress);

    public void deleteByIpAddress(String ipAddress);

}
