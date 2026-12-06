package com.lostfound.service;

import com.lostfound.model.Item;
import com.lostfound.model.ItemForm;
import com.lostfound.repository.ItemRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.NoSuchElementException;

@Service
public class ItemService {

    private final ItemRepository repository;
    private final FileStorageService storage;
    private final ImageAiService imageAi;

    public ItemService(ItemRepository repository, FileStorageService storage, ImageAiService imageAi) {
        this.repository = repository;
        this.storage = storage;
        this.imageAi = imageAi;
    }

    public List<Item> findByOwner(Long ownerId) {
        return repository.findByOwnerIdOrderByCreatedAtDesc(ownerId);
    }

    public Item create(ItemForm form, Long ownerId) throws IOException {
        ImageAiService.ImageAnalysis analysis = imageAi.analyze(form.image());
        String storedPath = storage.store(form.image());

        Item item = new Item();
        item.setOwnerId(ownerId);
        item.setType(form.type());
        item.setTitle(form.title().trim());
        item.setDescription(blankToNull(form.description()));
        item.setCategory(blankToNull(form.category()));
        String userColor = blankToNull(form.color());
        item.setColor(userColor != null ? userColor : analysis.dominantColor());
        item.setLocation(blankToNull(form.location()));
        item.setEventDate(form.eventDate());
        item.setContactName(form.contactName().trim());
        item.setContactInfo(form.contactInfo().trim());
        item.setImagePath(storedPath);
        item.setImageFingerprint(analysis.fingerprint());
        return repository.save(item);
    }

    public List<Item> search(Item.Type type, String category, Item.Status status, String q) {
        String query = blankToNull(q) == null ? null : q.trim().toLowerCase(Locale.ROOT);
        String cat = blankToNull(category);
        return repository.findAll(Sort.by(Sort.Direction.DESC, "createdAt")).stream()
                .filter(i -> type == null || i.getType() == type)
                .filter(i -> status == null || i.getStatus() == status)
                .filter(i -> cat == null || cat.equalsIgnoreCase(i.getCategory()))
                .filter(i -> query == null
                        || contains(i.getTitle(), query)
                        || contains(i.getDescription(), query)
                        || contains(i.getLocation(), query)
                        || contains(i.getColor(), query)
                        || contains(i.getCategory(), query))
                .toList();
    }

    public Item get(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Item #" + id + " not found"));
    }

    public Item markResolved(Long id) {
        Item item = get(id);
        item.setStatus(Item.Status.RESOLVED);
        return repository.save(item);
    }

    private static boolean contains(String field, String q) {
        return field != null && field.toLowerCase(Locale.ROOT).contains(q);
    }

    private static String blankToNull(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }
}
