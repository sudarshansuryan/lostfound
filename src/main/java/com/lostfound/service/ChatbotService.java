package com.lostfound.service;

import com.lostfound.model.Item;
import com.lostfound.repository.ItemRepository;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Smart AI chatbot combining live database item search with rule-based NLP intents.
 */
@Service
public class ChatbotService {

    private static final Set<String> SEARCH_STOP = Set.of(
            "find", "search", "look", "browse", "show", "any", "did", "anyone", "have", "has",
            "you", "seen", "the", "a", "an", "my", "near", "at", "in", "on", "for", "is", "are",
            "lost", "found", "item", "items", "report", "reports", "please", "me");

    private final ItemRepository repository;
    private final Map<String[], String> intents = new LinkedHashMap<>();

    public ChatbotService(ItemRepository repository) {
        this.repository = repository;
        intents.put(new String[]{"team", "developer", "developers", "creator", "creators", "members", "authors"},
                "This website is a group project built by Sudarshan, Gayatri Mahashetty, Atulkrishna Kiran, Bhoomika Panchal and Bhavani Toran. 🎓");
        intents.put(new String[]{"hello", "hi", "hey"},
                "Hello! 👋 I'm the Lost & Found assistant. Ask me to search items (e.g. 'find black wallet'), or ask about reporting, AI matching, or our team.");
        intents.put(new String[]{"match", "ai", "how", "work"},
                "AI matching compares item name, description, category, color, location, date, and visual photo similarity (dHash + color histogram) for a 0–100 score. You can also search by photo on Browse Items!");
        intents.put(new String[]{"claim", "return", "mine", "owner"},
                "The uploader's contact details are on the item page. Contact them and show proof (a photo, a bill, or a unique detail) to claim your item.");
        intents.put(new String[]{"login", "register", "signup", "account", "password"},
                "You need a free account to submit reports. Use Register in the top menu, or Login if you already have an account.");
        intents.put(new String[]{"photo", "image", "picture", "pic"},
                "Uploading a photo triggers AI Image Recognition (MobileNet + color detection) and saves the photo + visual fingerprint in the database for AI image matching. JPG/PNG/WEBP/GIF, max 5MB.");
        intents.put(new String[]{"free", "price", "cost", "charge", "pay"},
                "This website is completely free. 🙂");
        intents.put(new String[]{"safe", "privacy", "security", "scam"},
                "Safety tip: meet in a public place, ask about a unique detail of the item (like a scratch or sticker), and never send money in advance.");
        intents.put(new String[]{"thanks", "thank"},
                "You're welcome! Let me know if you need anything else. 😊");
    }

    public String reply(String message) {
        if (message == null || message.isBlank()) {
            return "Please type something and I'll try to help!";
        }
        String clean = message.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9 ]", " ");
        String padded = " " + clean + " ";

        // Live database count query
        if (padded.contains(" count ") || padded.contains(" how many ") || padded.contains(" stats ")) {
            long lost = repository.countByType(Item.Type.LOST);
            long found = repository.countByType(Item.Type.FOUND);
            long resolved = repository.countByStatus(Item.Status.RESOLVED);
            return String.format("Currently in the database: %d Lost report(s), %d Found report(s), and %d Reunited item(s).", lost, found, resolved);
        }

        // Check static intents first (except generic lost/found when user includes item keywords)
        for (Map.Entry<String[], String> e : intents.entrySet()) {
            for (String keyword : e.getKey()) {
                if (padded.contains(" " + keyword + " ")) {
                    return e.getValue();
                }
            }
        }

        // Live catalog search for item descriptions / queries
        List<String> queryTerms = Arrays.stream(clean.trim().split("\\s+"))
                .filter(t -> t.length() > 1 && !SEARCH_STOP.contains(t))
                .toList();

        Item.Type typeFilter = padded.contains(" found ") ? Item.Type.FOUND
                : padded.contains(" lost ") ? Item.Type.LOST : null;

        if (!queryTerms.isEmpty() || padded.contains(" show ") || padded.contains(" search ") || padded.contains(" find ")) {
            List<Item> openItems = typeFilter != null
                    ? repository.findByTypeAndStatus(typeFilter, Item.Status.OPEN)
                    : repository.findByStatus(Item.Status.OPEN);

            if (openItems.isEmpty()) {
                return "There are currently 0 open items in the Lost & Found database. Use 'Report Lost' or 'Report Found' to add the first item!";
            }

            List<Item> matched = openItems.stream()
                    .filter(it -> {
                        if (queryTerms.isEmpty()) return true;
                        String hay = (it.getTitle() + " " + nullToEmpty(it.getCategory()) + " "
                                + nullToEmpty(it.getColor()) + " " + nullToEmpty(it.getLocation()) + " "
                                + nullToEmpty(it.getDescription())).toLowerCase(Locale.ROOT);
                        return queryTerms.stream().anyMatch(hay::contains);
                    })
                    .limit(3)
                    .toList();

            if (!matched.isEmpty()) {
                String summary = matched.stream()
                        .map(it -> "• [" + it.getType() + "] " + it.getTitle()
                                + (it.getLocation() != null ? " (" + it.getLocation() + ")" : "")
                                + " — /item.html?id=" + it.getId())
                        .collect(Collectors.joining("\n"));
                return "Here is what I found in the database:\n" + summary;
            }
            return "No matching open items found in the database right now. Try 'Browse Items' or submit a report so AI can alert you when a match arrives.";
        }

        if (padded.contains(" lost ")) {
            return "If you lost something: go to 'Report Lost' and enter the item details and photo. AI will scan the photo and look for matching found items.";
        }
        if (padded.contains(" found ")) {
            return "If you found something: go to 'Report Found' and add the details and photo. As soon as a match appears, the owner can contact you.";
        }

        return "You can ask me to search items (e.g. 'find black wallet' or 'how many items'), or ask about 'match', 'claim', 'photo', 'login', or 'team'.";
    }

    private static String nullToEmpty(String s) {
        return s == null ? "" : s;
    }
}
