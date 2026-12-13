package com.example.nutrishop.viewmodel;

import android.app.Application;
import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.example.nutrishop.data.remote.FirebaseService;
import com.example.nutrishop.repository.ShopRepository;

public class AuthViewModel extends AndroidViewModel {

    private final FirebaseService firebaseService;
    private final MutableLiveData<Boolean> authSuccess = new MutableLiveData<>();
    private final MutableLiveData<String> authError = new MutableLiveData<>();
    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);

    public AuthViewModel(@NonNull Application application) {
        super(application);
        ShopRepository repo = new ShopRepository(application);
        this.firebaseService = repo.getFirebaseService();
    }

    public LiveData<Boolean> getAuthSuccess() {
        return authSuccess;
    }

    public LiveData<String> getAuthError() {
        return authError;
    }

    public LiveData<Boolean> getLoading() {
        return loading;
    }

    public void login(String email, String password) {
        if (email == null || email.trim().isEmpty() || password == null || password.isEmpty()) {
            authError.setValue("Unesite e-mail i lozinku");
            return;
        }
        loading.setValue(true);
        firebaseService.login(email.trim(), password, new FirebaseService.AuthCallback() {
            @Override
            public void onSuccess(String uid) {
                loading.postValue(false);
                authSuccess.postValue(true);
            }

            @Override
            public void onError(String message) {
                loading.postValue(false);
                authError.postValue(message);
            }
        });
    }

    public void register(String name, String email, String password) {
        if (name == null || name.trim().isEmpty()) {
            authError.setValue("Unesite ime");
            return;
        }
        if (email == null || email.trim().isEmpty() || password == null || password.length() < 6) {
            authError.setValue("Unesite ispravan e-mail i lozinku (min. 6 znakova)");
            return;
        }
        loading.setValue(true);
        firebaseService.register(name.trim(), email.trim(), password, new FirebaseService.AuthCallback() {
            @Override
            public void onSuccess(String uid) {
                loading.postValue(false);
                authSuccess.postValue(true);
            }

            @Override
            public void onError(String message) {
                loading.postValue(false);
                authError.postValue(message);
            }
        });
    }
}