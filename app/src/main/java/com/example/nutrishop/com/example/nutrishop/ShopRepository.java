package com.example.nutrishop.repository;

import android.content.Context;
import com.example.nutrishop.data.local.AppDatabase;
import com.example.nutrishop.data.local.CartDao;
import com.example.nutrishop.data.local.OrderDao;
import com.example.nutrishop.data.local.ProductDao;
import com.example.nutrishop.data.remote.FirebaseService;
import com.example.nutrishop.model.CartItem;
import com.example.nutrishop.model.Order;
import com.example.nutrishop.model.Product;
import com.example.nutrishop.model.UserProfile;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ShopRepository {

    public interface DataCallback<T> {
        void onResult(T data);
    }

    private final ProductDao productDao;
    private final CartDao cartDao;
    private final OrderDao orderDao;
    private final FirebaseService firebaseService;
    private final ExecutorService executor;

    public ShopRepository(Context context) {
        AppDatabase db = AppDatabase.getInstance(context);
        this.productDao = db.productDao();
        this.cartDao = db.cartDao();
        this.orderDao = db.orderDao();
        this.firebaseService = new FirebaseService();
        this.executor = Executors.newSingleThreadExecutor();
    }

    public ShopRepository(ProductDao productDao, CartDao cartDao, OrderDao orderDao,
                          FirebaseService firebaseService, ExecutorService executor) {
        this.productDao = productDao;
        this.cartDao = cartDao;
        this.orderDao = orderDao;
        this.firebaseService = firebaseService;
        this.executor = executor;
    }

    public void seedInitialProductsIfEmpty() {
        executor.execute(() -> {
            if (productDao.getProductCount() == 0) {
                List<Product> initial = getSampleProducts();
                productDao.insertAll(initial);
                try {
                    firebaseService.syncProducts(initial);
                } catch (Exception ignored) {
                }
            }
        });
    }

    public static List<Product> getSampleProducts() {
        List<Product> list = new ArrayList<>();
        list.add(new Product("p1", "Whey Protein Isolate 1kg", "Proteini",
                "Brzo apsorbujući protein sirutke za oporavak mišića nakon treninga.",
                64.0, true, true));
        list.add(new Product("p2", "Creatine Monohydrate 300g", "Suplementi",
                "Mikronizovani kreatin monohidrat za snagu i eksplozivnost.",
                32.0, false, true));
        list.add(new Product("p3", "Zobene Pahuljice Organske 1kg", "Zdrava hrana",
                "Prirodne cijele žitarice bogate vlaknima za zdrav doručak.",
                6.5, false, true));
        list.add(new Product("p4", "Omega-3 Fish Oil 120 caps", "Vitamini",
                "Esencijalne masne kiseline EPA i DHA za srce i zglobove.",
                24.0, true, false));
        list.add(new Product("p5", "Kikiriki Putar 100% 500g", "Zdrava hrana",
                "Bez dodanog šećera i palminog ulja, prirodan izvor zdravih masti.",
                11.5, true, true));
        list.add(new Product("p6", "Vitamin D3 + K2 Kapi", "Vitamini",
                "Podrška imunitetu, kostima i normalnoj funkciji mišića.",
                19.0, false, false));
        list.add(new Product("p7", "Bademi Sirovi Jezgra 500g", "Zdrava hrana",
                "Hrskava zdrava užina bogata vitaminom E i mineralima.",
                16.0, false, false));
        list.add(new Product("p8", "BCAA 2:1:1 400g", "Suplementi",
                "Esencijalne aminokiseline tokom ili poslije napornog treninga.",
                38.0, true, false));
        return list;
    }

    public void getAllProducts(DataCallback<List<Product>> callback) {
        executor.execute(() -> callback.onResult(productDao.getAllProducts()));
    }

    public void getRecommendedProducts(DataCallback<List<Product>> callback) {
        executor.execute(() -> callback.onResult(productDao.getRecommendedProducts()));
    }

    public void getPromoProducts(DataCallback<List<Product>> callback) {
        executor.execute(() -> callback.onResult(productDao.getPromoProducts()));
    }

    public void searchProducts(String query, DataCallback<List<Product>> callback) {
        executor.execute(() -> {
            if (query == null || query.trim().isEmpty()) {
                callback.onResult(productDao.getAllProducts());
            } else {
                callback.onResult(productDao.searchProducts(query.trim()));
            }
        });
    }

    public void addToCart(Product product, Runnable onDone) {
        executor.execute(() -> {
            CartItem existing = cartDao.getByProductId(product.getId());
            if (existing != null) {
                existing.setQuantity(existing.getQuantity() + 1);
                cartDao.update(existing);
            } else {
                cartDao.insert(new CartItem(product.getId(), product.getName(), product.getPrice(), 1));
            }
            if (onDone != null) {
                onDone.run();
            }
        });
    }

    public void updateCartQuantity(CartItem item, int newQty, Runnable onDone) {
        executor.execute(() -> {
            if (newQty <= 0) {
                cartDao.delete(item);
            } else {
                item.setQuantity(newQty);
                cartDao.update(item);
            }
            if (onDone != null) {
                onDone.run();
            }
        });
    }

    public void removeCartItem(CartItem item, Runnable onDone) {
        executor.execute(() -> {
            cartDao.delete(item);
            if (onDone != null) {
                onDone.run();
            }
        });
    }

    public void getCartItems(DataCallback<List<CartItem>> callback) {
        executor.execute(() -> callback.onResult(cartDao.getAllCartItems()));
    }

    public static double calculateCartTotal(List<CartItem> items) {
        if (items == null) {
            return 0.0;
        }
        double total = 0.0;
        for (CartItem item : items) {
            total += item.getPrice() * item.getQuantity();
        }
        return total;
    }

    public static String buildItemsSummary(List<CartItem> items) {
        if (items == null || items.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < items.size(); i++) {
            CartItem item = items.get(i);
            sb.append(item.getProductName()).append(" x").append(item.getQuantity());
            if (i < items.size() - 1) {
                sb.append(", ");
            }
        }
        return sb.toString();
    }

    public void placeOrder(List<CartItem> items, Runnable onDone) {
        executor.execute(() -> {
            if (items == null || items.isEmpty()) {
                if (onDone != null) {
                    onDone.run();
                }
                return;
            }
            String userId = firebaseService.getCurrentUserId();
            double total = calculateCartTotal(items);
            String summary = buildItemsSummary(items);
            Order order = new Order(userId, summary, total, "Na čekanju", System.currentTimeMillis());
            orderDao.insert(order);
            try {
                firebaseService.saveOrder(order);
            } catch (Exception ignored) {
            }
            cartDao.clearCart();
            if (onDone != null) {
                onDone.run();
            }
        });
    }

    public void getOrders(DataCallback<List<Order>> callback) {
        executor.execute(() -> {
            String uid = firebaseService.getCurrentUserId();
            List<Order> list = orderDao.getOrdersByUser(uid);
            if (list == null || list.isEmpty()) {
                list = orderDao.getAllOrders();
            }
            callback.onResult(list);
        });
    }

    public FirebaseService getFirebaseService() {
        return firebaseService;
    }
}