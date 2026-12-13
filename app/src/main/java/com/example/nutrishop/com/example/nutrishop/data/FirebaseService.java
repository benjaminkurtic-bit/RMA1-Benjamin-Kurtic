package com.example.nutrishop.data.remote;

import androidx.annotation.NonNull;
import com.example.nutrishop.model.Order;
import com.example.nutrishop.model.Product;
import com.example.nutrishop.model.UserProfile;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class FirebaseService {

    public interface AuthCallback {
        void onSuccess(String uid);
        void onError(String message);
    }

    public interface ProductsCallback {
        void onLoaded(List<Product> products);
        void onError(String message);
    }

    public interface ProfileCallback {
        void onLoaded(UserProfile profile);
        void onError(String message);
    }

    public interface ChatCallback {
        void onMessagesUpdated(List<String> messages);
    }

    private static class LocalAccount {
        final String uid;
        final String name;
        final String email;
        String password;

        LocalAccount(String uid, String name, String email, String password) {
            this.uid = uid;
            this.name = name;
            this.email = email;
            this.password = password;
        }
    }

    private static final Map<String, LocalAccount> LOCAL_USERS_BY_EMAIL = new HashMap<>();
    private static final Map<String, UserProfile> LOCAL_PROFILES = new HashMap<>();
    private static final List<Product> LOCAL_PRODUCTS = new ArrayList<>();
    private static final List<Order> LOCAL_ORDERS = new ArrayList<>();
    private static final Map<String, List<String>> LOCAL_CHATS = new HashMap<>();
    private static LocalAccount currentLocalUser = null;

    private final FirebaseAuth auth;
    private final DatabaseReference dbRef;

    public FirebaseService() {
        FirebaseAuth tempAuth = null;
        DatabaseReference tempDb = null;
        try {
            tempAuth = FirebaseAuth.getInstance();
            tempDb = FirebaseDatabase.getInstance().getReference();
        } catch (Exception ignored) {
        }
        this.auth = tempAuth;
        this.dbRef = tempDb;
    }

    public String getCurrentUserId() {
        if (auth != null) {
            FirebaseUser user = auth.getCurrentUser();
            return user != null ? user.getUid() : "guest";
        }
        return currentLocalUser != null ? currentLocalUser.uid : "guest";
    }

    public String getCurrentUserEmail() {
        if (auth != null) {
            FirebaseUser user = auth.getCurrentUser();
            return user != null && user.getEmail() != null ? user.getEmail() : "";
        }
        return currentLocalUser != null && currentLocalUser.email != null ? currentLocalUser.email : "";
    }

    public boolean isUserLoggedIn() {
        if (auth != null) {
            return auth.getCurrentUser() != null;
        }
        return currentLocalUser != null;
    }

    public void login(String email, String password, AuthCallback callback) {
        if (auth == null) {
            String cleanEmail = email != null ? email.trim().toLowerCase() : "";
            LocalAccount account = LOCAL_USERS_BY_EMAIL.get(cleanEmail);
            if (account != null && account.password.equals(password)) {
                currentLocalUser = account;
                if (callback != null) {
                    callback.onSuccess(account.uid);
                }
            } else if (!cleanEmail.isEmpty() && password != null && !password.isEmpty()) {
                // Ako korisnik testira direktno na Login ekranu bez prethodne registracije
                String uid = "local_" + Integer.toHexString(cleanEmail.hashCode());
                LocalAccount quickUser = new LocalAccount(uid, "Korisnik", cleanEmail, password);
                LOCAL_USERS_BY_EMAIL.put(cleanEmail, quickUser);
                LOCAL_PROFILES.putIfAbsent(uid, new UserProfile(uid, "Korisnik", cleanEmail, "", ""));
                currentLocalUser = quickUser;
                if (callback != null) {
                    callback.onSuccess(uid);
                }
            } else if (callback != null) {
                callback.onError("Unesite validan email i lozinku");
            }
            return;
        }

        auth.signInWithEmailAndPassword(email, password)
                .addOnSuccessListener(result -> {
                    String uid = result.getUser() != null ? result.getUser().getUid() : "";
                    if (callback != null) {
                        callback.onSuccess(uid);
                    }
                })
                .addOnFailureListener(e -> {
                    if (callback != null) {
                        callback.onError(e.getMessage());
                    }
                });
    }

    public void register(String name, String email, String password, AuthCallback callback) {
        if (auth == null) {
            String cleanEmail = email != null ? email.trim().toLowerCase() : "";
            String cleanName = (name != null && !name.trim().isEmpty()) ? name.trim() : "Korisnik";
            if (cleanEmail.isEmpty() || password == null || password.isEmpty()) {
                if (callback != null) {
                    callback.onError("Unesite ime, email i lozinku");
                }
                return;
            }
            String uid = "local_" + Integer.toHexString((cleanEmail + System.nanoTime()).hashCode());
            LocalAccount newAccount = new LocalAccount(uid, cleanName, cleanEmail, password);
            LOCAL_USERS_BY_EMAIL.put(cleanEmail, newAccount);
            LOCAL_PROFILES.put(uid, new UserProfile(uid, cleanName, cleanEmail, "", ""));
            currentLocalUser = newAccount;
            if (callback != null) {
                callback.onSuccess(uid);
            }
            return;
        }

        auth.createUserWithEmailAndPassword(email, password)
                .addOnSuccessListener(result -> {
                    String uid = result.getUser() != null ? result.getUser().getUid() : "";
                    UserProfile profile = new UserProfile(uid, name, email, "", "");
                    if (dbRef != null && !uid.isEmpty()) {
                        dbRef.child("users").child(uid).setValue(profile);
                    }
                    if (callback != null) {
                        callback.onSuccess(uid);
                    }
                })
                .addOnFailureListener(e -> {
                    if (callback != null) {
                        callback.onError(e.getMessage());
                    }
                });
    }

    public void logout() {
        if (auth != null) {
            auth.signOut();
        }
        currentLocalUser = null;
    }

    public void changePassword(String newPassword, AuthCallback callback) {
        if (auth == null) {
            if (currentLocalUser == null) {
                if (callback != null) {
                    callback.onError("Korisnik nije prijavljen");
                }
                return;
            }
            if (newPassword == null || newPassword.isEmpty()) {
                if (callback != null) {
                    callback.onError("Unesite novu lozinku");
                }
                return;
            }
            currentLocalUser.password = newPassword;
            if (callback != null) {
                callback.onSuccess(currentLocalUser.uid);
            }
            return;
        }

        FirebaseUser user = auth.getCurrentUser();
        if (user == null) {
            if (callback != null) {
                callback.onError("Korisnik nije prijavljen");
            }
            return;
        }
        user.updatePassword(newPassword)
                .addOnSuccessListener(unused -> {
                    if (callback != null) {
                        callback.onSuccess(user.getUid());
                    }
                })
                .addOnFailureListener(e -> {
                    if (callback != null) {
                        callback.onError(e.getMessage());
                    }
                });
    }

    public void saveUserProfile(UserProfile profile) {
        if (profile == null || profile.getUid() == null || profile.getUid().isEmpty()) {
            return;
        }
        LOCAL_PROFILES.put(profile.getUid(), profile);
        if (dbRef != null) {
            dbRef.child("users").child(profile.getUid()).setValue(profile);
        }
    }

    public void loadUserProfile(String uid, ProfileCallback callback) {
        if (dbRef == null) {
            UserProfile saved = LOCAL_PROFILES.get(uid);
            if (callback != null) {
                if (saved != null) {
                    callback.onLoaded(saved);
                } else {
                    String name = currentLocalUser != null ? currentLocalUser.name : "";
                    callback.onLoaded(new UserProfile(uid, name, getCurrentUserEmail(), "", ""));
                }
            }
            return;
        }

        dbRef.child("users").child(uid).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                UserProfile profile = snapshot.getValue(UserProfile.class);
                if (callback != null) {
                    if (profile != null) {
                        callback.onLoaded(profile);
                    } else {
                        callback.onLoaded(new UserProfile(uid, "", getCurrentUserEmail(), "", ""));
                    }
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                if (callback != null) {
                    callback.onError(error.getMessage());
                }
            }
        });
    }

    public void syncProducts(List<Product> products) {
        if (products == null) {
            return;
        }
        LOCAL_PRODUCTS.clear();
        LOCAL_PRODUCTS.addAll(products);

        if (dbRef != null) {
            for (Product p : products) {
                if (p != null && p.getId() != null) {
                    dbRef.child("products").child(p.getId()).setValue(p);
                }
            }
        }
    }

    public void fetchProducts(ProductsCallback callback) {
        if (dbRef == null) {
            if (callback != null) {
                callback.onLoaded(new ArrayList<>(LOCAL_PRODUCTS));
            }
            return;
        }

        dbRef.child("products").addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                List<Product> list = new ArrayList<>();
                for (DataSnapshot child : snapshot.getChildren()) {
                    Product p = child.getValue(Product.class);
                    if (p != null) {
                        list.add(p);
                    }
                }
                if (callback != null) {
                    callback.onLoaded(list);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                if (callback != null) {
                    callback.onError(error.getMessage());
                }
            }
        });
    }

    public void saveOrder(Order order) {
        if (order == null) {
            return;
        }
        LOCAL_ORDERS.add(order);

        if (dbRef != null) {
            String key = dbRef.child("orders").push().getKey();
            if (key != null) {
                dbRef.child("orders").child(key).setValue(order);
            }
        }
    }

    public void sendSupportMessage(String senderName, String text) {
        String uid = getCurrentUserId();
        String formatted = senderName + ": " + text;
        LOCAL_CHATS.computeIfAbsent(uid, k -> new ArrayList<>()).add(formatted);

        if (dbRef != null) {
            String key = dbRef.child("support_chat").child(uid).push().getKey();
            if (key != null) {
                dbRef.child("support_chat").child(uid).child(key).setValue(formatted);
            }
        }
    }

    public void listenSupportMessages(ChatCallback callback) {
        String uid = getCurrentUserId();
        if (dbRef == null) {
            if (callback != null) {
                List<String> msgs = LOCAL_CHATS.getOrDefault(uid, new ArrayList<>());
                callback.onMessagesUpdated(new ArrayList<>(msgs));
            }
            return;
        }

        dbRef.child("support_chat").child(uid).addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                List<String> msgs = new ArrayList<>();
                for (DataSnapshot child : snapshot.getChildren()) {
                    String val = child.getValue(String.class);
                    if (val != null) {
                        msgs.add(val);
                    }
                }
                if (callback != null) {
                    callback.onMessagesUpdated(msgs);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
            }
        });
    }
}