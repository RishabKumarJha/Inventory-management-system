import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpExchange;
import java.io.*;
import java.net.InetSocketAddress;
import java.util.List;

public class Server {
    public static void main(String[] args) throws Exception {
        // Create server on port 8080
        HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0);

        // Define routes - like a menu of what the server can do
        server.createContext("/api/products", new ProductsHandler());
        server.createContext("/api/add", new AddProductHandler());
        server.createContext("/api/delete", new DeleteProductHandler());
        server.createContext("/api/search", new SearchHandler());
        server.createContext("/", new FrontendHandler());

        server.start();
        System.out.println("Server started on port 8080!");
    }

    // Handler to GET all products
    static class ProductsHandler implements HttpHandler {
        public void handle(HttpExchange exchange) throws IOException {
            // Allow frontend to talk to backend (CORS)
            exchange.getResponseHeaders().add("Access-Control-Allow-Origin", "*");
            exchange.getResponseHeaders().add("Content-Type", "application/json");

            if (exchange.getRequestMethod().equals("GET")) {
                ProductDAO dao = new ProductDAO();
                List<Product> products = dao.getAllProducts();

                // Convert products list to JSON string manually
                StringBuilder json = new StringBuilder("[");
                for (int i = 0; i < products.size(); i++) {
                    Product p = products.get(i);
                    json.append("{")
                        .append("\"id\":").append(p.getId()).append(",")
                        .append("\"name\":\"").append(p.getName()).append("\",")
                        .append("\"quantity\":").append(p.getQuantity()).append(",")
                        .append("\"price\":").append(p.getPrice()).append(",")
                        .append("\"category\":\"").append(p.getCategory()).append("\"")
                        .append("}");
                    if (i < products.size() - 1) json.append(",");
                }
                json.append("]");

                byte[] response = json.toString().getBytes();
                exchange.sendResponseHeaders(200, response.length);
                OutputStream os = exchange.getResponseBody();
                os.write(response);
                os.close();
            }
        }
    }

    // Handler to ADD a product
    static class AddProductHandler implements HttpHandler {
        public void handle(HttpExchange exchange) throws IOException {
            exchange.getResponseHeaders().add("Access-Control-Allow-Origin", "*");
            exchange.getResponseHeaders().add("Content-Type", "application/json");

            if (exchange.getRequestMethod().equals("OPTIONS")) {
                exchange.getResponseHeaders().add("Access-Control-Allow-Methods", "POST, OPTIONS");
                exchange.getResponseHeaders().add("Access-Control-Allow-Headers", "Content-Type");
                exchange.sendResponseHeaders(204, -1);
                return;
            }

            if (exchange.getRequestMethod().equals("POST")) {
                // Read the request body
                InputStream is = exchange.getRequestBody();
                String body = new String(is.readAllBytes());

                // Parse JSON manually
                String name = extractValue(body, "name");
                int quantity = Integer.parseInt(extractValue(body, "quantity"));
                double price = Double.parseDouble(extractValue(body, "price"));
                String category = extractValue(body, "category");

                Product p = new Product(0, name, quantity, price, category);
                ProductDAO dao = new ProductDAO();
                boolean success = dao.addProduct(p);

                String response = success ? "{\"message\":\"Product added!\"}" : "{\"message\":\"Failed!\"}";
                byte[] responseBytes = response.getBytes();
                exchange.sendResponseHeaders(200, responseBytes.length);
                OutputStream os = exchange.getResponseBody();
                os.write(responseBytes);
                os.close();
            }
        }
    }

    // Handler to DELETE a product
    static class DeleteProductHandler implements HttpHandler {
        public void handle(HttpExchange exchange) throws IOException {
            exchange.getResponseHeaders().add("Access-Control-Allow-Origin", "*");
            exchange.getResponseHeaders().add("Content-Type", "application/json");

            if (exchange.getRequestMethod().equals("OPTIONS")) {
                exchange.getResponseHeaders().add("Access-Control-Allow-Methods", "DELETE, OPTIONS");
                exchange.getResponseHeaders().add("Access-Control-Allow-Headers", "Content-Type");
                exchange.sendResponseHeaders(204, -1);
                return;
            }

            if (exchange.getRequestMethod().equals("DELETE")) {
                String query = exchange.getRequestURI().getQuery();
                int id = Integer.parseInt(query.split("=")[1]);

                ProductDAO dao = new ProductDAO();
                boolean success = dao.deleteProduct(id);

                String response = success ? "{\"message\":\"Deleted!\"}" : "{\"message\":\"Failed!\"}";
                byte[] responseBytes = response.getBytes();
                exchange.sendResponseHeaders(200, responseBytes.length);
                OutputStream os = exchange.getResponseBody();
                os.write(responseBytes);
                os.close();
            }
        }
    }

    // Handler to SEARCH products
    static class SearchHandler implements HttpHandler {
        public void handle(HttpExchange exchange) throws IOException {
            exchange.getResponseHeaders().add("Access-Control-Allow-Origin", "*");
            exchange.getResponseHeaders().add("Content-Type", "application/json");

            if (exchange.getRequestMethod().equals("GET")) {
                String query = exchange.getRequestURI().getQuery();
                String keyword = query.split("=")[1];

                ProductDAO dao = new ProductDAO();
                List<Product> products = dao.searchProducts(keyword);

                StringBuilder json = new StringBuilder("[");
                for (int i = 0; i < products.size(); i++) {
                    Product p = products.get(i);
                    json.append("{")
                        .append("\"id\":").append(p.getId()).append(",")
                        .append("\"name\":\"").append(p.getName()).append("\",")
                        .append("\"quantity\":").append(p.getQuantity()).append(",")
                        .append("\"price\":").append(p.getPrice()).append(",")
                        .append("\"category\":\"").append(p.getCategory()).append("\"")
                        .append("}");
                    if (i < products.size() - 1) json.append(",");
                }
                json.append("]");

                byte[] response = json.toString().getBytes();
                exchange.sendResponseHeaders(200, response.length);
                OutputStream os = exchange.getResponseBody();
                os.write(response);
                os.close();
            }
        }
    }

    // Helper method to extract values from JSON string
    static String extractValue(String json, String key) {
        String searchKey = "\"" + key + "\":";
        int start = json.indexOf(searchKey) + searchKey.length();
        char startChar = json.charAt(start);
        if (startChar == '"') {
            start++;
            int end = json.indexOf("\"", start);
            return json.substring(start, end);
        } else {
            int end = json.indexOf(",", start);
            if (end == -1) end = json.indexOf("}", start);
            return json.substring(start, end).trim();
        }
    }


    // Handler to serve the frontend HTML file
static class FrontendHandler implements HttpHandler {
    public void handle(HttpExchange exchange) throws IOException {
        File file = new File("../frontend/index.html");
        byte[] response = java.nio.file.Files.readAllBytes(file.toPath());
        exchange.getResponseHeaders().add("Content-Type", "text/html");
        exchange.sendResponseHeaders(200, response.length);
        OutputStream os = exchange.getResponseBody();
        os.write(response);
        os.close();
    }
}
}