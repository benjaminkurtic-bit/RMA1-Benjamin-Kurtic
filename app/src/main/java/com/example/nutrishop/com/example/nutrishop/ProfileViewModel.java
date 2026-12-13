package com.example.nutrishop.viewmodel;

import android.app.Application;
import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.example.nutrishop.data.remote.FirebaseService;
import com.example.nutrishop.model.Order;
import com.example.nutrishop.model.UserProfile;
import com.example.nutrishop.repository.ShopRepository;
import java.util.List;

public class ProfileViewModel extends AndroidViewModel {

    private final ShopRepository repository;
    private final FirebaseService firebaseService;
    private final MutableLiveData<UserProfile> profile = new MutableLiveData<>();
    private final MutableLiveData<List<Order>> orders = new MutableLiveData<>();
    private final MutableLiveData<List<String>> chatMessages = new MutableLiveData<>();
    private final MutableLiveData<String> message = new MutableLiveData<>();

    public ProfileViewModel(@NonNull Application application) {
        super(application);
        this.repository = new ShopRepository(application);
        this.firebaseService = repository.getFirebaseService();
    }

    public LiveData<UserProfile> getProfile() {
        return profile;
    }

    public LiveData<List<Order>> getOrders() {
        return orders;
    }

    public LiveData<List<String>> getChatMessages() {
        return chatMessages;
    }

    public LiveData<String> getMessage() {
        return message;
    }

    public void loadProfileAndOrders() {
        String uid = firebaseService.getCurrentUserId();
        firebaseService.loadUserProfile(uid, new FirebaseService.ProfileCallback() {
            @Override
            public void onLoaded(UserProfile loaded) {
                profile.postValue(loaded);
            }

            @Override
            public void onError(String err) {
                profile.postValue(new UserProfile(uid, "Korisnik", firebaseService.getCurrentUserEmail(), "", ""));
            }
        });
        repository.getOrders(orders::postValue);
        firebaseService.listenSupportMessages(chatMessages::postValue);
    }

    public void saveProfile(String name, String address, String phone) {
        String uid = firebaseService.getCurrentUserId();
        String email = firebaseService.getCurrentUserEmail();
        UserProfile updated = new UserProfile(uid, name, email, address, phone);
        firebaseService.saveUserProfile(updated);
        profile.setValue(updated);
        message.setValue("Podaci profila sačuvani");
    }

    public void changePassword(String newPassword) {
        if (newPassword == null || newPassword.length() < 6) {
            message.setValue("Nova lozinka mora imati najmanje 6 znakova");
            return;
        }
        firebaseService.changePassword(newPassword, new FirebaseService.AuthCallback() {
            @Override
            public void onSuccess(String uid) {
                message.postValue("Lozinka uspješno promijenjena");
            }

            @Override
            public void onError(String err) {
                message.postValue(err);
            }
        });
    }

    public void sendChatMessage(String text) {
        if (text == null || text.trim().isEmpty()) {
            return;
        }
        UserProfile p = profile.getValue();
        String sender = (p != null && p.getName() != null && !p.getName().isEmpty()) ? p.getName() : "Korisnik";
        firebaseService.sendSupportMessage(sender, text.trim());
    }

    public void logout() {
        firebaseService.logout();
    }
}