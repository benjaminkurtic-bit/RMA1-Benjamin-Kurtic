package com.example.nutrishop.data.local;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import com.example.nutrishop.model.Order;
import java.util.List;

@Dao
public interface OrderDao {

    @Insert
    void insert(Order order);

    @Query("SELECT * FROM orders WHERE userId = :userId ORDER BY timestamp DESC")
    List<Order> getOrdersByUser(String userId);

    @Query("SELECT * FROM orders ORDER BY timestamp DESC")
    List<Order> getAllOrders();
}