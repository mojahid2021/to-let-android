package com.mojahid.to_let.data.local;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.mojahid.to_let.data.remote.dto.MeResponse;
import com.mojahid.to_let.data.remote.dto.UserDto;

import java.lang.reflect.Type;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Thread-safe SharedPreferences-backed session store for the JWT token,
 * user profile, effective role permissions, active workspace mode, and saved property IDs.
 */
public class SessionManager {

    private static final String PREFS_NAME = "tolet_auth_prefs";
    private static final String KEY_TOKEN = "auth_token";
    private static final String KEY_USER_JSON = "auth_user_json";
    private static final String KEY_PERMISSIONS_JSON = "auth_permissions_json";
    private static final String KEY_LANDLORD_MODE = "ui_landlord_mode";
    private static final String KEY_SAVED_PROPERTIES = "saved_property_ids";

    private static final Type PERMISSIONS_LIST_TYPE = new TypeToken<List<String>>() {}.getType();

    private final SharedPreferences prefs;
    private final Gson gson;
    private final Object lock = new Object();

    @Nullable
    private String cachedToken;
    @Nullable
    private UserDto cachedUser;
    @Nullable
    private List<String> cachedPermissions;

    public SessionManager(@NonNull Context context, @NonNull Gson gson) {
        this.prefs = context.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        this.gson = gson;
        loadFromPrefs();
    }

    private void loadFromPrefs() {
        synchronized (lock) {
            cachedToken = prefs.getString(KEY_TOKEN, null);

            String userJson = prefs.getString(KEY_USER_JSON, null);
            if (userJson != null && !userJson.isEmpty()) {
                try {
                    cachedUser = gson.fromJson(userJson, UserDto.class);
                } catch (Exception ignored) {
                    cachedUser = null;
                }
            }

            String permissionsJson = prefs.getString(KEY_PERMISSIONS_JSON, null);
            if (permissionsJson != null && !permissionsJson.isEmpty()) {
                try {
                    cachedPermissions = gson.fromJson(permissionsJson, PERMISSIONS_LIST_TYPE);
                } catch (Exception ignored) {
                    cachedPermissions = Collections.emptyList();
                }
            }
        }
    }

    public boolean saveAuthSession(@NonNull String token, @Nullable UserDto user) {
        synchronized (lock) {
            cachedToken = token;
            cachedUser = user;

            SharedPreferences.Editor editor = prefs.edit()
                    .putString(KEY_TOKEN, token);

            if (user != null) {
                editor.putString(KEY_USER_JSON, gson.toJson(user));
            } else {
                editor.remove(KEY_USER_JSON);
            }

            return editor.commit();
        }
    }

    public boolean updateProfile(@NonNull MeResponse me) {
        synchronized (lock) {
            UserDto user = me.toUserDto();
            List<String> permissions = me.getPermissions();
            cachedUser = user;
            cachedPermissions = permissions;

            SharedPreferences.Editor editor = prefs.edit()
                    .putString(KEY_USER_JSON, gson.toJson(user))
                    .putString(KEY_PERMISSIONS_JSON, gson.toJson(permissions));

            if (!hasAnyPermissionInList(
                    permissions,
                    PermissionConstants.PROPERTY_MY_PROPERTIES_VIEW,
                    PermissionConstants.PROPERTY_CREATE,
                    PermissionConstants.TOUR_PROPERTY_REQUESTS_VIEW,
                    PermissionConstants.BOOKING_PROPERTY_APPLICATIONS_VIEW
            )) {
                editor.putBoolean(KEY_LANDLORD_MODE, false);
            }

            return editor.commit();
        }
    }

    public boolean saveUserOnly(@NonNull UserDto user) {
        synchronized (lock) {
            cachedUser = user;
            return prefs.edit()
                    .putString(KEY_USER_JSON, gson.toJson(user))
                    .commit();
        }
    }

    @Nullable
    public String getToken() {
        synchronized (lock) {
            if (cachedToken == null) {
                cachedToken = prefs.getString(KEY_TOKEN, null);
            }
            return cachedToken;
        }
    }

    @Nullable
    public UserDto getUser() {
        synchronized (lock) {
            if (cachedUser == null) {
                String json = prefs.getString(KEY_USER_JSON, null);
                if (json != null && !json.isEmpty()) {
                    try {
                        cachedUser = gson.fromJson(json, UserDto.class);
                    } catch (Exception ignored) {
                        return null;
                    }
                }
            }
            return cachedUser;
        }
    }

    @Nullable
    public String getCurrentUserId() {
        UserDto user = getUser();
        return user != null ? user.getId() : null;
    }

    @NonNull
    public List<String> getPermissions() {
        synchronized (lock) {
            if (cachedPermissions != null) {
                return cachedPermissions;
            }
            return Collections.emptyList();
        }
    }

    public boolean hasPermission(@NonNull String permission) {
        List<String> perms = getPermissions();
        return perms.contains(permission);
    }

    public boolean hasAnyPermission(@NonNull String... permissions) {
        return hasAnyPermissionInList(getPermissions(), permissions);
    }

    private static boolean hasAnyPermissionInList(
            @NonNull List<String> granted,
            @NonNull String... required
    ) {
        for (String r : required) {
            if (granted.contains(r)) {
                return true;
            }
        }
        return false;
    }

    public boolean isLandlordCapable() {
        return hasAnyPermission(
                PermissionConstants.PROPERTY_MY_PROPERTIES_VIEW,
                PermissionConstants.PROPERTY_CREATE,
                PermissionConstants.TOUR_PROPERTY_REQUESTS_VIEW,
                PermissionConstants.BOOKING_PROPERTY_APPLICATIONS_VIEW
        );
    }

    public boolean isLandlordMode() {
        synchronized (lock) {
            if (!isLandlordCapable()) {
                return false;
            }
            return prefs.getBoolean(KEY_LANDLORD_MODE, false);
        }
    }

    public void setLandlordMode(boolean enabled) {
        synchronized (lock) {
            boolean actual = enabled && isLandlordCapable();
            prefs.edit().putBoolean(KEY_LANDLORD_MODE, actual).commit();
        }
    }

    public boolean isPropertySaved(@NonNull String propertyId) {
        synchronized (lock) {
            Set<String> saved = prefs.getStringSet(KEY_SAVED_PROPERTIES, Collections.emptySet());
            return saved.contains(propertyId);
        }
    }

    public boolean toggleSavedProperty(@NonNull String propertyId) {
        synchronized (lock) {
            Set<String> current = prefs.getStringSet(KEY_SAVED_PROPERTIES, Collections.emptySet());
            Set<String> next = new HashSet<>(current);
            boolean isNowSaved;
            if (next.contains(propertyId)) {
                next.remove(propertyId);
                isNowSaved = false;
            } else {
                next.add(propertyId);
                isNowSaved = true;
            }
            prefs.edit().putStringSet(KEY_SAVED_PROPERTIES, next).commit();
            return isNowSaved;
        }
    }

    public boolean hasToken() {
        String token = getToken();
        return token != null && !token.trim().isEmpty();
    }

    public boolean clearSession() {
        synchronized (lock) {
            cachedToken = null;
            cachedUser = null;
            cachedPermissions = null;
            return prefs.edit().clear().commit();
        }
    }
}
