package ui.request;

import java.util.*;

public class Headers {
    private final Map<String, List<String>> headerMap = new LinkedHashMap<>();

    public void setHeaders(Map<String, String> headers) {
        if (headers != null && !headers.isEmpty()) {
            headers.forEach(this::addHeader);
        }
    }

    public void addHeader(String key, String value) {
        this.headerMap.computeIfAbsent(key, k -> new ArrayList<>()).add(value);
    }

    public void setBasicAuthHeader(String username, String password) {
        String token = username + ":" + password;
        String encoded = Base64.getEncoder().encodeToString(token.getBytes());
        addHeader("Authorization", "Basic " + encoded);
    }

    public Map<String, String> toMap() {
        Map<String, String> flatMap = new LinkedHashMap<>();
        headerMap.forEach((key, values) -> {
            flatMap.put(key, String.join(", ", values));
        });
        return flatMap;
    }

    public String[] toArray() {
        List<String> flatList = new ArrayList<>();
        headerMap.forEach((key, values) -> {
            for (String value : values) { flatList.add(key); flatList.add(value); }
        });
        return flatList.toArray(new String[0]);
    }
}
