package ba.riboshop.web;

import ba.riboshop.service.ContactService;
import ba.riboshop.web.dto.ShopDtos.ContactDto;
import ba.riboshop.web.dto.ShopDtos.ContactRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/contact")
public class ContactController {
    private final ContactService contacts;

    public ContactController(ContactService contacts) {
        this.contacts = contacts;
    }

    @PostMapping
    public ContactDto create(@Valid @RequestBody ContactRequest request) {
        return contacts.create(request);
    }
}
