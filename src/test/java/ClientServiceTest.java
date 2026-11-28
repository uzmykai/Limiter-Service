import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.uz.model.Client;
import org.uz.model.request.ClientRequest;
import org.uz.repository.ClientRepository;
import org.uz.service.impl.ClientServiceImpl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ClientServiceTest {
    @InjectMocks
    ClientServiceImpl clientService;

    @Mock
    ClientRepository repository;

    @Test
    void registersClientWithItsIpAddress() {
        when(repository.save(any(Client.class))).thenAnswer(invocation -> invocation.getArgument(0));
        ClientRequest request = new ClientRequest();
        request.setIpAddress("192.0.2.1");
        request.setStatus("active");

        var response = clientService.registerClient(request);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(request.getIpAddress(), ((Client) response.getBody().getData()).getIpAddress());
    }
}
