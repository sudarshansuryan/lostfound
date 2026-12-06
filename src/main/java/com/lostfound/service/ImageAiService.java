package com.lostfound.service;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Server-side Computer Vision helper for uploaded item photos.
 * Computes a compact visual fingerprint (64-bit perceptual dHash + 27-bin RGB histogram)
 * and dominant foreground color using standard JDK ImageIO (no external native libs needed).
 */
@Service
public class ImageAiService {

    public record ImageAnalysis(String fingerprint, String dominantColor) {}

    public ImageAnalysis analyze(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return new ImageAnalysis(null, null);
        }
        try {
            return analyzeBytes(file.getBytes());
        } catch (IOException e) {
            return new ImageAnalysis(null, null);
        }
    }

    public ImageAnalysis analyzeBytes(byte[] bytes) {
        if (bytes == null || bytes.length == 0) {
            return new ImageAnalysis(null, null);
        }
        try {
            BufferedImage src = ImageIO.read(new ByteArrayInputStream(bytes));
            if (src == null) {
                return new ImageAnalysis(null, null);
            }
            String dHash = computeDHash(src);
            double[] hist = computeColorHistogram(src);
            String color = detectDominantColor(src);

            StringBuilder sb = new StringBuilder(dHash).append("|");
            for (int i = 0; i < hist.length; i++) {
                if (i > 0) sb.append(",");
                sb.append(String.format(Locale.ROOT, "%.4f", hist[i]));
            }
            return new ImageAnalysis(sb.toString(), color);
        } catch (Exception e) {
            return new ImageAnalysis(null, null);
        }
    }

    /**
     * Compare two stored fingerprints (dHash + 27-bin histogram).
     * Returns similarity in [0.0, 1.0].
     */
    public double compareFingerprints(String fpA, String fpB) {
        if (fpA == null || fpB == null || !fpA.contains("|") || !fpB.contains("|")) {
            return 0.0;
        }
        String[] partsA = fpA.split("\\|", 2);
        String[] partsB = fpB.split("\\|", 2);
        double hashSim = dHashSimilarity(partsA[0], partsB[0]);
        double histSim = cosineSimilarity(parseVector(partsA[1]), parseVector(partsB[1]));
        return 0.52 * hashSim + 0.48 * histSim;
    }

    private static String computeDHash(BufferedImage src) {
        BufferedImage scaled = resize(src, 9, 8);
        StringBuilder bits = new StringBuilder(64);
        for (int y = 0; y < 8; y++) {
            for (int x = 0; x < 8; x++) {
                double l1 = luminance(scaled.getRGB(x, y));
                double l2 = luminance(scaled.getRGB(x + 1, y));
                bits.append(l1 > l2 ? '1' : '0');
            }
        }
        return bits.toString();
    }

    private static double[] computeColorHistogram(BufferedImage src) {
        BufferedImage scaled = resize(src, 48, 48);
        double[] hist = new double[27];
        for (int y = 0; y < 48; y++) {
            for (int x = 0; x < 48; x++) {
                int rgb = scaled.getRGB(x, y);
                int r = (rgb >> 16) & 0xFF;
                int g = (rgb >> 8) & 0xFF;
                int b = rgb & 0xFF;
                int rBin = Math.min(2, r / 86);
                int gBin = Math.min(2, g / 86);
                int bBin = Math.min(2, b / 86);
                hist[rBin * 9 + gBin * 3 + bBin] += 1.0;
            }
        }
        double mag = 0;
        for (double v : hist) mag += v * v;
        mag = Math.sqrt(mag);
        if (mag > 0) {
            for (int i = 0; i < hist.length; i++) hist[i] /= mag;
        }
        return hist;
    }

    private static String detectDominantColor(BufferedImage src) {
        BufferedImage scaled = resize(src, 40, 40);
        double cornerLum = (luminance(scaled.getRGB(1, 1))
                + luminance(scaled.getRGB(38, 1))
                + luminance(scaled.getRGB(1, 38))
                + luminance(scaled.getRGB(38, 38))) / 4.0;

        Map<String, Double> weights = new HashMap<>();
        for (int y = 0; y < 40; y++) {
            for (int x = 0; x < 40; x++) {
                int rgb = scaled.getRGB(x, y);
                int r = (rgb >> 16) & 0xFF;
                int g = (rgb >> 8) & 0xFF;
                int b = rgb & 0xFF;
                double lum = luminance(rgb);
                int spread = Math.max(r, Math.max(g, b)) - Math.min(r, Math.min(g, b));
                double w = (Math.abs(lum - cornerLum) < 22 && spread < 24) ? 0.15 : 1.0;
                String name = classifyColorName(r, g, b);
                weights.merge(name, w, Double::sum);
            }
        }
        return weights.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse(null);
    }

    private static String classifyColorName(int r, int g, int b) {
        float[] hsb = Color.RGBtoHSB(r, g, b, null);
        float hue = hsb[0] * 360f;
        float sat = hsb[1];
        float bri = hsb[2];

        if (bri < 0.20f) return "Black";
        if (bri > 0.88f && sat < 0.18f) return "White";
        if (sat < 0.16f) return bri > 0.58f ? "Silver" : "Gray";

        if (hue < 22 || hue >= 340) return bri < 0.42f ? "Brown" : "Red";
        if (hue < 45) return bri < 0.48f ? "Brown" : "Orange";
        if (hue < 70) return "Yellow";
        if (hue < 165) return "Green";
        if (hue < 255) return bri < 0.45f ? "Navy" : "Blue";
        return "Purple";
    }

    private static BufferedImage resize(BufferedImage src, int w, int h) {
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(src, 0, 0, w, h, null);
        g.dispose();
        return out;
    }

    private static double luminance(int rgb) {
        int r = (rgb >> 16) & 0xFF;
        int g = (rgb >> 8) & 0xFF;
        int b = rgb & 0xFF;
        return 0.299 * r + 0.587 * g + 0.114 * b;
    }

    private static double dHashSimilarity(String a, String b) {
        if (a == null || b == null || a.length() != b.length() || a.isEmpty()) return 0.0;
        int same = 0;
        for (int i = 0; i < a.length(); i++) {
            if (a.charAt(i) == b.charAt(i)) same++;
        }
        return (double) same / a.length();
    }

    private static double[] parseVector(String csv) {
        String[] parts = csv.split(",");
        double[] vec = new double[parts.length];
        for (int i = 0; i < parts.length; i++) {
            try {
                vec[i] = Double.parseDouble(parts[i]);
            } catch (NumberFormatException ignored) {
                vec[i] = 0.0;
            }
        }
        return vec;
    }

    private static double cosineSimilarity(double[] a, double[] b) {
        if (a.length == 0 || a.length != b.length) return 0.0;
        double dot = 0, ma = 0, mb = 0;
        for (int i = 0; i < a.length; i++) {
            dot += a[i] * b[i];
            ma += a[i] * a[i];
            mb += b[i] * b[i];
        }
        double denom = Math.sqrt(ma) * Math.sqrt(mb);
        return denom == 0 ? 0.0 : dot / denom;
    }
}
