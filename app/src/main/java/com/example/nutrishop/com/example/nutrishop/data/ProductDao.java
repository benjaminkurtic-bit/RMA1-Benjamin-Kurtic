package com.example.nutrishop.data.local;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import com.example.nutrishop.model.Product;
import java.util.List;

@Dao
public interface ProductDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertAll(List<Product> products);

    @Query("SELECT * FROM products")
    List<Product> getAllProducts();

    @Query("SELECT * FROM products WHERE recommended = 1")
    List<Product> getRecommendedProducts();

    @Query("SELECT * FROM products WHERE promo = 1")
    List<Product> getPromoProducts();

    @Query("SELECT * FROM products WHERE name LIKE '%' || :query || '%' OR category LIKE '%' || :query || '%'")
    List<Product> searchProducts(String query);

    @Query("SELECT COUNT(*) FROM products")
    int getProductCount();
}