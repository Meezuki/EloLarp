package com.marco.elolarp.data;

import android.util.Base64;

import org.json.JSONArray;
import org.json.JSONObject;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Encodes and decodes friend circles to/from Base64/JSON for zero-backend sharing.
 */
public class CircleCodec {

    private static final String PREFIX = "ELOLARP1:";

    public static class DecodedCircle {
        public final String name;
        public final List<String> members;

        public DecodedCircle(String name, List<String> members) {
            this.name = name;
            this.members = members;
        }
    }

    public static String encode(String circleName, List<String> usernames) throws Exception {
        JSONObject root = new JSONObject();
        root.put("name", circleName != null && !circleName.trim().isEmpty() ? circleName.trim() : "Shared Circle");
        JSONArray arr = new JSONArray();
        if (usernames != null) {
            for (String u : usernames) {
                if (u != null && !u.trim().isEmpty()) {
                    arr.put(u.trim().toLowerCase());
                }
            }
        }
        root.put("members", arr);
        byte[] bytes = root.toString().getBytes(StandardCharsets.UTF_8);
        return PREFIX + Base64.encodeToString(bytes, Base64.NO_WRAP);
    }

    public static DecodedCircle decode(String rawInput) throws Exception {
        if (rawInput == null || rawInput.trim().isEmpty()) {
            throw new IllegalArgumentException("Circle code is empty.");
        }
        String trimmed = rawInput.trim();
        String jsonStr;

        if (trimmed.startsWith("{")) {
            jsonStr = trimmed;
        } else {
            String base64Part = trimmed.startsWith(PREFIX)
                    ? trimmed.substring(PREFIX.length()).trim()
                    : trimmed;
            byte[] decodedBytes = Base64.decode(base64Part, Base64.DEFAULT);
            jsonStr = new String(decodedBytes, StandardCharsets.UTF_8);
        }

        JSONObject root = new JSONObject(jsonStr);
        String name = root.optString("name", "Imported Circle").trim();
        if (name.isEmpty()) {
            name = "Imported Circle";
        }
        JSONArray arr = root.optJSONArray("members");
        List<String> members = new ArrayList<>();
        if (arr != null) {
            for (int i = 0; i < arr.length(); i++) {
                String u = arr.optString(i, "").trim().toLowerCase();
                if (!u.isEmpty() && !members.contains(u)) {
                    members.add(u);
                }
            }
        }
        return new DecodedCircle(name, members);
    }
}
