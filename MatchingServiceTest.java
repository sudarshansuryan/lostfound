package com.lostfound.service;

import com.lostfound.model.Item;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertTrue;

class MatchingServiceTest {

    private final MatchingService service = new MatchingService(null); // score() does not use the repository

    private static Item item(Item.Type type, String title, String category, String color, String location, LocalDate date) {
        Item i = new Item();
        i.setType(type);
        i.setTitle(title);
        i.setCategory(category);
        i.setColor(color);
        i.setLocation(location);
        i.setEventDate(date);
        return i;
    }

    @Test
    void similarItemsScoreHigh() {
        LocalDate d = LocalDate.of(2026, 11, 20);
        Item lost = item(Item.Type.LOST, "Black leather wallet", "Wallet", "Black", "Central Library Pune", d);
        Item found = item(Item.Type.FOUND, "Black wallet", "Wallet", "black", "Central Library", d.plusDays(1));
        assertTrue(service.score(lost, found).score() >= 60);
    }

    @Test
    void unrelatedItemsScoreLow() {
        Item lost = item(Item.Type.LOST, "Black leather wallet", "Wallet", "Black", "Central Library", LocalDate.of(2026, 11, 20));
        Item found = item(Item.Type.FOUND, "Silver house keys", "Keys", "Silver", "Railway Station", LocalDate.of(2026, 5, 2));
        assertTrue(service.score(lost, found).score() < 25);
    }

    @Test
    void imageFingerprintsCompareVisually() throws Exception {
        ImageAiService ai = new ImageAiService();
        byte[] blueA = pngBytes(new Color(20, 60, 200));
        byte[] blueB = pngBytes(new Color(25, 65, 205));
        byte[] red = pngBytes(new Color(210, 30, 30));

        var fpA = ai.analyzeBytes(blueA);
        var fpB = ai.analyzeBytes(blueB);
        var fpRed = ai.analyzeBytes(red);

        assertTrue(ai.compareFingerprints(fpA.fingerprint(), fpB.fingerprint())
                > ai.compareFingerprints(fpA.fingerprint(), fpRed.fingerprint()));
    }

    private static byte[] pngBytes(Color c) throws Exception {
        BufferedImage img = new BufferedImage(32, 32, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, 32, 32);
        g.setColor(c);
        g.fillRect(8, 8, 16, 16);
        g.dispose();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(img, "png", out);
        return out.toByteArray();
    }
}
