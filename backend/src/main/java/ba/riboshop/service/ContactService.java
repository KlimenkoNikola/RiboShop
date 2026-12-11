package ba.riboshop.service;

import ba.riboshop.domain.ContactMessage;
import ba.riboshop.repo.ContactMessageRepository;
import ba.riboshop.web.ApiException;
import ba.riboshop.web.dto.CatalogDtos.PageResponse;
import ba.riboshop.web.dto.ShopDtos.ContactDto;
import ba.riboshop.web.dto.ShopDtos.ContactRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
public class ContactService {
    private final ContactMessageRepository messages;

    public ContactService(ContactMessageRepository messages) {
        this.messages = messages;
    }

    @Transactional
    public ContactDto create(ContactRequest request) {
        ContactMessage message = new ContactMessage();
        message.setName(request.name().trim());
        message.setEmail(request.email().trim());
        message.setMessage(request.message().trim());
        message.setReadFlag(false);
        message.setCreatedAt(Instant.now());
        messages.save(message);
        return toDto(message);
    }

    @Transactional(readOnly = true)
    public PageResponse<ContactDto> list(int page, int size) {
        Page<ContactMessage> result = messages.findAllByOrderByCreatedAtDesc(PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50)));
        return new PageResponse<>(result.getContent().stream().map(this::toDto).toList(), result.getNumber(), result.getSize(), result.getTotalElements());
    }

    @Transactional
    public ContactDto markRead(Long id, boolean read) {
        ContactMessage message = messages.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Poruka nije pronadjena."));
        message.setReadFlag(read);
        return toDto(message);
    }

    private ContactDto toDto(ContactMessage message) {
        return new ContactDto(message.getId(), message.getName(), message.getEmail(), message.getMessage(), message.isReadFlag(), message.getCreatedAt());
    }
}
