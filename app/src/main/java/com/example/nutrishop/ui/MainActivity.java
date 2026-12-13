package com.example.nutrishop.ui;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.nutrishop.R;
import com.example.nutrishop.adapter.CartAdapter;
import com.example.nutrishop.adapter.OrderAdapter;
import com.example.nutrishop.adapter.ProductAdapter;
import com.example.nutrishop.model.CartItem;
import com.example.nutrishop.viewmodel.ProfileViewModel;
import com.example.nutrishop.viewmodel.ShopViewModel;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private ShopViewModel shopViewModel;
    private ProfileViewModel profileViewModel;

    private LinearLayout sectionHome, sectionProducts, sectionProfile, sectionSettings;
    private ProductAdapter promoAdapter, recommendedAdapter, allProductsAdapter;
    private CartAdapter cartAdapter;
    private OrderAdapter orderAdapter;
    private TextView tvCartTotal, tvChatMessages;
    private EditText etProfileName, etProfileAddress, etProfilePhone;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        shopViewModel = new ViewModelProvider(this).get(ShopViewModel.class);
        profileViewModel = new ViewModelProvider(this).get(ProfileViewModel.class);

        bindViews();
        setupRecyclerViews();
        setupNavigation();
        setupSettings();
        observeViewModels();

        shopViewModel.loadHomeData();
        shopViewModel.loadAllProducts();
        shopViewModel.loadCart();
        profileViewModel.loadProfileAndOrders();
    }

    private void bindViews() {
        sectionHome = findViewById(R.id.sectionHome);
        sectionProducts = findViewById(R.id.sectionProducts);
        sectionProfile = findViewById(R.id.sectionProfile);
        sectionSettings = findViewById(R.id.sectionSettings);

        tvCartTotal = findViewById(R.id.tvCartTotal);
        tvChatMessages = findViewById(R.id.tvChatMessages);

        etProfileName = findViewById(R.id.etProfileName);
        etProfileAddress = findViewById(R.id.etProfileAddress);
        etProfilePhone = findViewById(R.id.etProfilePhone);

        EditText etSearch = findViewById(R.id.etSearchProduct);
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                shopViewModel.searchProducts(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        Button btnCheckout = findViewById(R.id.btnCheckout);
        btnCheckout.setOnClickListener(v -> {
            shopViewModel.checkout();
            profileViewModel.loadProfileAndOrders();
        });

        Button btnSaveProfile = findViewById(R.id.btnSaveProfile);
        btnSaveProfile.setOnClickListener(v -> profileViewModel.saveProfile(
                etProfileName.getText().toString(),
                etProfileAddress.getText().toString(),
                etProfilePhone.getText().toString()
        ));

        EditText etNewPassword = findViewById(R.id.etNewPassword);
        Button btnChangePassword = findViewById(R.id.btnChangePassword);
        btnChangePassword.setOnClickListener(v -> {
            profileViewModel.changePassword(etNewPassword.getText().toString());
            etNewPassword.setText("");
        });

        EditText etChatInput = findViewById(R.id.etChatInput);
        Button btnSendChat = findViewById(R.id.btnSendChat);
        btnSendChat.setOnClickListener(v -> {
            profileViewModel.sendChatMessage(etChatInput.getText().toString());
            etChatInput.setText("");
        });

        Button btnLogout = findViewById(R.id.btnLogout);
        btnLogout.setOnClickListener(v -> {
            profileViewModel.logout();
            startActivity(new Intent(MainActivity.this, LoginActivity.class));
            finish();
        });
    }

    private void setupRecyclerViews() {
        ProductAdapter.OnAddToCartClickListener addListener = product -> shopViewModel.addToCart(product);

        promoAdapter = new ProductAdapter(addListener);
        RecyclerView rvPromo = findViewById(R.id.rvPromoProducts);
        rvPromo.setLayoutManager(new LinearLayoutManager(this));
        rvPromo.setAdapter(promoAdapter);

        recommendedAdapter = new ProductAdapter(addListener);
        RecyclerView rvRec = findViewById(R.id.rvRecommendedProducts);
        rvRec.setLayoutManager(new LinearLayoutManager(this));
        rvRec.setAdapter(recommendedAdapter);

        allProductsAdapter = new ProductAdapter(addListener);
        RecyclerView rvAll = findViewById(R.id.rvAllProducts);
        rvAll.setLayoutManager(new LinearLayoutManager(this));
        rvAll.setAdapter(allProductsAdapter);

        cartAdapter = new CartAdapter(new CartAdapter.OnCartActionListener() {
            @Override
            public void onQuantityChange(CartItem item, int newQty) {
                shopViewModel.updateQuantity(item, newQty);
            }

            @Override
            public void onRemoveItem(CartItem item) {
                shopViewModel.removeCartItem(item);
            }
        });
        RecyclerView rvCart = findViewById(R.id.rvCartItems);
        rvCart.setLayoutManager(new LinearLayoutManager(this));
        rvCart.setAdapter(cartAdapter);

        orderAdapter = new OrderAdapter();
        RecyclerView rvOrders = findViewById(R.id.rvOrders);
        rvOrders.setLayoutManager(new LinearLayoutManager(this));
        rvOrders.setAdapter(orderAdapter);
    }

    private void setupNavigation() {
        findViewById(R.id.btnNavHome).setOnClickListener(v -> showSection(sectionHome));
        findViewById(R.id.btnNavShop).setOnClickListener(v -> {
            showSection(sectionProducts);
            shopViewModel.loadAllProducts();
            shopViewModel.loadCart();
        });
        findViewById(R.id.btnNavProfile).setOnClickListener(v -> {
            showSection(sectionProfile);
            profileViewModel.loadProfileAndOrders();
        });
        findViewById(R.id.btnNavSettings).setOnClickListener(v -> showSection(sectionSettings));
    }

    private void showSection(View target) {
        sectionHome.setVisibility(target == sectionHome ? View.VISIBLE : View.GONE);
        sectionProducts.setVisibility(target == sectionProducts ? View.VISIBLE : View.GONE);
        sectionProfile.setVisibility(target == sectionProfile ? View.VISIBLE : View.GONE);
        sectionSettings.setVisibility(target == sectionSettings ? View.VISIBLE : View.GONE);
    }

    private void setupSettings() {
        SharedPreferences prefs = getSharedPreferences("nutrishop_prefs", MODE_PRIVATE);

        Switch switchDark = findViewById(R.id.switchDarkTheme);
        boolean darkEnabled = prefs.getBoolean("dark_theme", false);
        switchDark.setChecked(darkEnabled);
        switchDark.setOnCheckedChangeListener((buttonView, isChecked) -> {
            prefs.edit().putBoolean("dark_theme", isChecked).apply();
            AppCompatDelegate.setDefaultNightMode(
                    isChecked ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO);
        });

        Switch switchNotif = findViewById(R.id.switchNotifications);
        switchNotif.setChecked(prefs.getBoolean("notifications", true));
        switchNotif.setOnCheckedChangeListener((buttonView, isChecked) ->
                prefs.edit().putBoolean("notifications", isChecked).apply());

        Spinner spinnerLang = findViewById(R.id.spinnerLanguage);
        String[] langs = {"Bosanski / Hrvatski / Srpski", "English"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, langs);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerLang.setAdapter(adapter);
        spinnerLang.setSelection(prefs.getInt("language_idx", 0));
    }

    private void observeViewModels() {
        shopViewModel.getPromoProducts().observe(this, promoAdapter::setItems);
        shopViewModel.getRecommendedProducts().observe(this, recommendedAdapter::setItems);
        shopViewModel.getAllProducts().observe(this, allProductsAdapter::setItems);
        shopViewModel.getCartItems().observe(this, cartAdapter::setItems);

        shopViewModel.getCartTotal().observe(this, total -> {
            double val = total != null ? total : 0.0;
            tvCartTotal.setText(String.format(Locale.getDefault(), "Ukupno: %.2f KM", val));
        });

        shopViewModel.getStatusMessage().observe(this, msg -> {
            if (msg != null && !msg.isEmpty()) {
                Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
            }
        });

        profileViewModel.getProfile().observe(this, p -> {
            if (p != null) {
                etProfileName.setText(p.getName());
                etProfileAddress.setText(p.getAddress());
                etProfilePhone.setText(p.getPhone());
            }
        });

        profileViewModel.getOrders().observe(this, orderAdapter::setOrders);

        profileViewModel.getChatMessages().observe(this, this::renderChat);

        profileViewModel.getMessage().observe(this, msg -> {
            if (msg != null && !msg.isEmpty()) {
                Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void renderChat(List<String> messages) {
        if (messages == null || messages.isEmpty()) {
            tvChatMessages.setText("Nema poruka");
            return;
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < messages.size(); i++) {
            sb.append(messages.get(i));
            if (i < messages.size() - 1) {
                sb.append("\n");
            }
        }
        tvChatMessages.setText(sb.toString());
    }
}