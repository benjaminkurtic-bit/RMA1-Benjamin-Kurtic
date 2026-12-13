package com.example.nutrishop.viewmodel;

import android.app.Application;
import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.example.nutrishop.model.CartItem;
import com.example.nutrishop.model.Product;
import com.example.nutrishop.repository.ShopRepository;
import java.util.List;

public class ShopViewModel extends AndroidViewModel {

    private final ShopRepository repository;
    private final MutableLiveData<List<Product>> recommendedProducts = new MutableLiveData<>();
    private final MutableLiveData<List<Product>> promoProducts = new MutableLiveData<>();
    private final MutableLiveData<List<Product>> allProducts = new MutableLiveData<>();
    private final MutableLiveData<List<CartItem>> cartItems = new MutableLiveData<>();
    private final MutableLiveData<Double> cartTotal = new MutableLiveData<>(0.0);
    private final MutableLiveData<String> statusMessage = new MutableLiveData<>();

    public ShopViewModel(@NonNull Application application) {
        super(application);
        this.repository = new ShopRepository(application);
        this.repository.seedInitialProductsIfEmpty();
    }

    public LiveData<List<Product>> getRecommendedProducts() {
        return recommendedProducts;
    }

    public LiveData<List<Product>> getPromoProducts() {
        return promoProducts;
    }

    public LiveData<List<Product>> getAllProducts() {
        return allProducts;
    }

    public LiveData<List<CartItem>> getCartItems() {
        return cartItems;
    }

    public LiveData<Double> getCartTotal() {
        return cartTotal;
    }

    public LiveData<String> getStatusMessage() {
        return statusMessage;
    }

    public void loadHomeData() {
        repository.getRecommendedProducts(recommendedProducts::postValue);
        repository.getPromoProducts(promoProducts::postValue);
    }

    public void loadAllProducts() {
        repository.getAllProducts(allProducts::postValue);
    }

    public void searchProducts(String query) {
        repository.searchProducts(query, allProducts::postValue);
    }

    public void addToCart(Product product) {
        repository.addToCart(product, () -> {
            statusMessage.postValue("Dodano u korpu: " + product.getName());
            loadCart();
        });
    }

    public void loadCart() {
        repository.getCartItems(items -> {
            cartItems.postValue(items);
            cartTotal.postValue(ShopRepository.calculateCartTotal(items));
        });
    }

    public void updateQuantity(CartItem item, int newQty) {
        repository.updateCartQuantity(item, newQty, this::loadCart);
    }

    public void removeCartItem(CartItem item) {
        repository.removeCartItem(item, this::loadCart);
    }

    public void checkout() {
        List<CartItem> current = cartItems.getValue();
        if (current == null || current.isEmpty()) {
            statusMessage.postValue("Korpa je prazna");
            return;
        }
        repository.placeOrder(current, () -> {
            statusMessage.postValue("Narudžba uspješno kreirana");
            loadCart();
        });
    }
}