import java.net.URI;
import java.net.http.*;
import java.util.*;
import java.util.regex.*;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

public class Simulator {
    static final HttpClient HTTP = HttpClient.newHttpClient();
    static String base;

    public static void main(String[] args) throws Exception {
        base = args.length > 0 ? args[0] : "http://localhost:8080";
        String loc = "{\"lat\":19.0760,\"lng\":72.8777}";
        String all = call("/api/eval/actors", null,
                "{\"riders\":100,\"restaurants\":10,\"customers\":20,\"near\":" + loc + ",\"rider_capacity\":2}");
        String[] a = all.split("\"restaurants\"");
        String[] b = a[1].split("\"customers\"");
        var riders = actors(a[0]);
        var restaurants = actors(b[0]);
        var customers = actors(b[1]);
        for (var r : riders) call("/api/riders/" + r[0] + "/location", r[1], loc);

        for (int i = 0; i < 200; i++) {
            var rest = restaurants.get(i % restaurants.size());
            var cust = customers.get(i % customers.size());
            String order = call("/api/orders", cust[1], "{\"restaurant_id\":" + rest[0]
                            + ",\"items\":[{\"item_code\":\"DOSA\",\"quantity\":1}],\"drop\":" + loc + "}",
                    "Idempotency-Key", UUID.randomUUID().toString());
            String id = find(order, "\"id\":(\\d+)");
            pay(id, find(order, "\"total\":([0-9.]+)"));
            for (String s : List.of("ACCEPTED", "READY"))
                call("/api/orders/" + id + "/status", rest[1], "{\"status\":\"" + s + "\"}");
        }
        int accepted = 0;
        for (int round = 0; round < 20; round++) {
            for (var r : riders) {
                call("/api/riders/" + r[0] + "/location", r[1], loc);
                var m = Pattern.compile("\"offer_id\":(\\d+)").matcher(call("/api/riders/" + r[0] + "/offers", r[1], null));
                while (m.find())
                    if (call("/api/riders/" + r[0] + "/offers/" + m.group(1) + "/accept", r[1], "").contains("\"status\":\"READY\""))
                        accepted++;
            }
            System.out.println("Round " + round + " assigned orders: " + accepted + " / 200");
            if (accepted >= 200) break;
            Thread.sleep(3000);
        }
    }

    static void pay(String orderId, String amount) throws Exception {
        String body = "{\"id\":\"evt_" + UUID.randomUUID() + "\",\"type\":\"payment.succeeded\",\"data\":{\"order_id\":"
                + orderId + ",\"amount\":" + amount + "}}";
        long t = System.currentTimeMillis() / 1000;
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec("whsec_aiopen_r2_test".getBytes(), "HmacSHA256"));
        String sig = HexFormat.of().formatHex(mac.doFinal((t + "." + body).getBytes()));
        call("/api/payments/webhook", null, body, "X-Signature", "t=" + t + ",v1=" + sig);
    }

    static String call(String path, String token, String body, String... headers) throws Exception {
        var req = HttpRequest.newBuilder(URI.create(base + path)).header("Content-Type", "application/json");
        if (token != null) req.header("Authorization", "Bearer " + token);
        if (headers.length == 2) req.header(headers[0], headers[1]);
        if (body != null) req.POST(HttpRequest.BodyPublishers.ofString(body));
        return HTTP.send(req.build(), HttpResponse.BodyHandlers.ofString()).body();
    }

    static List<String[]> actors(String json) {
        var list = new ArrayList<String[]>();
        var m = Pattern.compile("\"id\":(\\d+),\"token\":\"([^\"]+)\"").matcher(json);
        while (m.find()) list.add(new String[]{m.group(1), m.group(2)});
        return list;
    }

    static String find(String text, String regex) {
        var m = Pattern.compile(regex).matcher(text);
        if (!m.find()) throw new IllegalStateException("Unexpected response: " + text);
        return m.group(1);
    }
}