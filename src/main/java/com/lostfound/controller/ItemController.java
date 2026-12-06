package com.lostfound.controller;

import com.lostfound.model.Item;
import com.lostfound.model.ItemForm;
import com.lostfound.model.MatchResult;
import com.lostfound.model.User;
import com.lostfound.repository.ItemRepository;
import com.lostfound.service.AuthService;
import com.lostfound.service.ImageAiService;
import com.lostfound.service.ItemService;
import com.lostfound.service.MatchingService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ItemController {

    private final ItemService itemService;
    private final MatchingService matchingService;
    private final ItemRepository repository;
    private final AuthService authService;
    private final ImageAiService imageAi;

    public ItemController(ItemService itemService, MatchingService matchingService,
                          ItemRepository repository, AuthService authService, ImageAiService imageAi) {
        this.itemService = itemService;
        this.matchingService = matchingService;
        this.repository = repository;
        this.authService = authService;
        this.imageAi = imageAi;
    }

    /** Report a new LOST / FOUND item (login required; multipart form + optional image). */
    @PostMapping(value = "/items", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> create(@Valid @ModelAttribute ItemForm form,
                                      @RequestHeader(value = "Authorization", required = false) String authHeader)
            throws IOException {
        User user = authService.require(authHeader);
        Item saved = itemService.create(form, user.getId());
        List<MatchResult> matches = matchingService.findMatches(saved);
        return Map.of("item", saved, "matches", matches);
    }

    /** Search + filter: /api/items?type=LOST&category=Phone&q=black&status=OPEN */
    @GetMapping("/items")
    public List<Item> list(@RequestParam(required = false) Item.Type type,
                           @RequestParam(required = false) String category,
                           @RequestParam(required = false) Item.Status status,
                           @RequestParam(required = false) String q) {
        return itemService.search(type, category, status, q);
    }

    /** The logged-in user's own reports. */
    @GetMapping("/items/mine")
    public List<Item> mine(@RequestHeader(value = "Authorization", required = false) String authHeader) {
        return itemService.findByOwner(authService.require(authHeader).getId());
    }

    @GetMapping("/items/{id}")
    public Item get(@PathVariable Long id) {
        return itemService.get(id);
    }

    /** AI matching: opposite-type items that look similar to this one. */
    @GetMapping("/items/{id}/matches")
    public List<MatchResult> matches(@PathVariable Long id) {
        return matchingService.findMatches(itemService.get(id));
    }

    /** Visual AI matching: upload a photo to find visually similar items in the database. */
    @PostMapping(value = "/items/match-photo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Map<String, Object> matchByPhoto(@RequestParam("photo") MultipartFile photo,
                                            @RequestParam(value = "type", required = false) Item.Type type) {
        ImageAiService.ImageAnalysis analysis = imageAi.analyze(photo);
        List<MatchResult> matches = matchingService.findPhotoMatches(photo, type);
        return Map.of(
                "dominantColor", analysis.dominantColor() != null ? analysis.dominantColor() : "",
                "matches", matches);
    }

    /** Quick server-side AI color & visual check for an uploaded photo. */
    @PostMapping(value = "/ai/analyze-image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Map<String, Object> analyzeImage(@RequestParam("image") MultipartFile image) {
        ImageAiService.ImageAnalysis analysis = imageAi.analyze(image);
        return Map.of(
                "dominantColor", analysis.dominantColor() != null ? analysis.dominantColor() : "",
                "fingerprintReady", analysis.fingerprint() != null);
    }

    /** Item recovered / returned -> RESOLVED. Only the item's owner can do this. */
    @PatchMapping("/items/{id}/resolve")
    public Item resolve(@PathVariable Long id,
                        @RequestHeader(value = "Authorization", required = false) String authHeader) {
        User user = authService.require(authHeader);
        Item item = itemService.get(id);
        if (!user.getId().equals(item.getOwnerId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the owner of the item can resolve it.");
        }
        return itemService.markResolved(id);
    }

    @GetMapping("/stats")
    public Map<String, Long> stats() {
        return Map.of(
                "lost", repository.countByType(Item.Type.LOST),
                "found", repository.countByType(Item.Type.FOUND),
                "resolved", repository.countByStatus(Item.Status.RESOLVED));
    }
}
