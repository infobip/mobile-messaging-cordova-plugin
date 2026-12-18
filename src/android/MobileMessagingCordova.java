//
//  MobileMessagingCordova.java
//  MobileMessagingCordova
//
// Copyright (c) 2016-2025 Infobip Limited
// Licensed under the Apache License, Version 2.0
//

package org.apache.cordova.plugin;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Application;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.res.Resources;
import android.content.res.AssetManager;
import android.graphics.Color;
import android.os.AsyncTask;
import android.os.Build;
import android.preference.PreferenceManager;
import android.graphics.drawable.Drawable;


import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;

import android.util.Log;

import org.infobip.mobile.messaging.mobileapi.apiavailability.ApiAvailability;

import com.google.gson.reflect.TypeToken;

import org.apache.cordova.CallbackContext;
import org.apache.cordova.CordovaPlugin;
import org.apache.cordova.PluginResult;
import org.apache.cordova.CordovaInterface;
import org.infobip.mobile.messaging.BroadcastParameter;
import org.infobip.mobile.messaging.CustomAttributesMapper;
import org.infobip.mobile.messaging.Event;
import org.infobip.mobile.messaging.Installation;
import org.infobip.mobile.messaging.Message;
import org.infobip.mobile.messaging.MobileMessaging;
import org.infobip.mobile.messaging.MobileMessagingCore;
import org.infobip.mobile.messaging.MobileMessagingProperty;
import org.infobip.mobile.messaging.NotificationSettings;
import org.infobip.mobile.messaging.SuccessPending;
import org.infobip.mobile.messaging.inbox.Inbox;
import org.infobip.mobile.messaging.inbox.MobileInbox;
import org.infobip.mobile.messaging.inbox.InboxMapper;
import org.infobip.mobile.messaging.inbox.MobileInboxFilterOptions;
import org.infobip.mobile.messaging.inbox.MobileInboxFilterOptionsJson;
import org.infobip.mobile.messaging.plugins.InstallationJson;
import org.infobip.mobile.messaging.plugins.MessageJson;
import org.infobip.mobile.messaging.plugins.PersonalizationCtx;
import org.infobip.mobile.messaging.plugins.UserJson;
import org.infobip.mobile.messaging.User;
import org.infobip.mobile.messaging.api.appinstance.UserCustomEventAtts;
import org.infobip.mobile.messaging.api.support.http.serialization.JsonSerializer;
import org.infobip.mobile.messaging.app.ActivityLifecycleMonitor;
import org.infobip.mobile.messaging.dal.json.JSONArrayAdapter;
import org.infobip.mobile.messaging.dal.json.JSONObjectAdapter;
import org.infobip.mobile.messaging.interactive.InteractiveEvent;
import org.infobip.mobile.messaging.interactive.MobileInteractive;
import org.infobip.mobile.messaging.interactive.NotificationAction;
import org.infobip.mobile.messaging.interactive.NotificationCategory;
import org.infobip.mobile.messaging.logging.MobileMessagingLogger;
import org.infobip.mobile.messaging.mobileapi.InternalSdkError;
import org.infobip.mobile.messaging.mobileapi.MobileMessagingError;
import org.infobip.mobile.messaging.mobileapi.Result;
import org.infobip.mobile.messaging.CustomEvent;
import org.infobip.mobile.messaging.storage.MessageStore;
import org.infobip.mobile.messaging.storage.SQLiteMessageStore;
import org.infobip.mobile.messaging.util.Cryptor;
import org.infobip.mobile.messaging.util.DeviceInformation;
import org.infobip.mobile.messaging.util.PreferenceHelper;
import org.infobip.mobile.messaging.util.StringUtils;
import org.infobip.mobile.messaging.chat.InAppChat;
import org.infobip.mobile.messaging.chat.core.JwtProvider;
import org.infobip.mobile.messaging.chat.core.JwtProvider.JwtCallback;
import org.infobip.mobile.messaging.chat.core.InAppChatException;
import org.infobip.mobile.messaging.chat.core.widget.LivechatWidgetLanguage;
import org.infobip.mobile.messaging.chat.core.MultithreadStrategy;
import org.infobip.mobile.messaging.chat.core.InAppChatEvent;
import org.infobip.mobile.messaging.chat.view.InAppChatErrorsHandler;
import org.infobip.mobile.messaging.chat.view.styles.InAppChatTheme;
import org.infobip.mobile.messaging.chat.view.styles.PluginChatCustomization;
import org.infobip.mobile.messaging.chat.view.styles.PluginChatCustomization.DrawableLoader;
import org.infobip.mobile.messaging.chat.view.styles.InAppChatUiMode;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Type;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;

public class MobileMessagingCordova extends CordovaPlugin {
    public static final String TAG = "MobileMessagingCordova";

    private static final int REQ_CODE_LOC_PERMISSION_FOR_INIT = 1;
    private static final int REQ_CODE_RESOLVE_GOOGLE_ERROR = 2;
    private static final int REQ_CODE_POST_NOTIFICATIONS = 3;

    private static final String FUNCTION_INIT = "init";
    private static final String FUNCTION_REGISTER_RECEIVER = "registerReceiver";
    private static final String FUNCTION_SAVE_USER = "saveUser";
    private static final String FUNCTION_FETCH_USER = "fetchUser";
    private static final String FUNCTION_GET_USER = "getUser";
    private static final String FUNCTION_SAVE_INSTALLATION = "saveInstallation";
    private static final String FUNCTION_FETCH_INSTALLATION = "fetchInstallation";
    private static final String FUNCTION_GET_INSTALLATION = "getInstallation";
    private static final String FUNCTION_PERSONALIZE = "personalize";
    private static final String FUNCTION_DEPERSONALIZE = "depersonalize";
    private static final String FUNCTION_DEPERSONALIZE_INSTALLATION = "depersonalizeInstallation";
    private static final String FUNCTION_SET_INSTALLATION_AS_PRIMARY = "setInstallationAsPrimary";

    private static final String FUNCTION_SHOW_DIALOG_FOR_ERROR = "showDialogForError";
    private static final String FUNCTION_MARK_MESSAGES_SEEN = "markMessagesSeen";
    private static final String FUNCTION_MESSAGESTORAGE_REGISTER = "messageStorage_register";
    private static final String FUNCTION_MESSAGESTORAGE_UNREGISTER = "messageStorage_unregister";
    private static final String FUNCTION_MESSAGESTORAGE_FINDALL_RESULT = "messageStorage_findAllResult";
    private static final String FUNCTION_DEF_MESSAGESTORAGE_FIND = "defaultMessageStorage_find";
    private static final String FUNCTION_DEF_MESSAGESTORAGE_FINDALL = "defaultMessageStorage_findAll";
    private static final String FUNCTION_DEF_MESSAGESTORAGE_DELETE = "defaultMessageStorage_delete";
    private static final String FUNCTION_DEF_MESSAGESTORAGE_DELETEALL = "defaultMessageStorage_deleteAll";

    private static final String FUNCTION_SUBMIT_EVENT_IMMEDIATELY = "submitEventImmediately";
    private static final String FUNCTION_SUBMIT_EVENT = "submitEvent";

    private static final String FUNCTION_REGISTER_FOR_POST_NOTIFICATIONS = "registerForAndroidRemoteNotifications";
    private static final String FUNCTION_ENABLE_PLATFORM_NATIVE_LOGGING = "enablePlatformNativeLogging";

    private static final String FUNCTION_MOBILE_FETCH_INBOX = "fetchInboxMessages";
    private static final String FUNCTION_MOBILE_FETCH_INBOX_WITHOUT_TOKEN = "fetchInboxMessagesWithoutToken";
    private static final String FUNCTION_MOBILE_INBOX_SET_SEEN = "setInboxMessagesSeen";
    private static final String FUNCTION_MOBILE_INBOX_DELETE = "deleteInboxMessages";
    private static final String FUNCTION_MOBILE_INBOX_DELETE_WITHOUT_TOKEN = "deleteInboxMessagesWithoutToken";
    private static final String FUNCTION_SET_USER_DATA_JWT = "setUserDataJwt";
    private static final String FUNCTION_CLEANUP = "cleanup";

    public static final String EVENT_KEY_ID = "internalEventId";
    private static final String EVENT_TOKEN_RECEIVED = "tokenReceived";
    private static final String EVENT_REGISTRATION_UPDATED = "registrationUpdated";
    private static final String EVENT_INSTALLATION_UPDATED = "installationUpdated";
    private static final String EVENT_USER_UPDATED = "userUpdated";
    private static final String EVENT_PERSONALIZED = "personalized";
    private static final String EVENT_DEPERSONALIZED = "depersonalized";
    private static final String EVENT_DEEPLINK = "deeplink";

    private static final String EVENT_NOTIFICATION_TAPPED = "notificationTapped";
    private static final String EVENT_NOTIFICATION_ACTION_TAPPED = "actionTapped";
    private static final String EVENT_MESSAGE_RECEIVED = "messageReceived";
    private static final String EVENT_MESSAGESTORAGE_START = "messageStorage.start";
    private static final String EVENT_MESSAGESTORAGE_SAVE = "messageStorage.save";
    private static final String EVENT_MESSAGESTORAGE_FIND_ALL = "messageStorage.findAll";

    public static final String EVENT_PLATFORM_NATIVE_LOGS_SENT = "internal.platformNativeLogSent";

    private static final String FUNCTION_INAPP_CHAT_SHOW = "showChat";
    private static final String FUNCTION_INAPP_CHAT_GET_MESSAGE_COUNTER = "getMessageCounter";
    private static final String FUNCTION_INAPP_CHAT_IS_AVAILABLE = "isChatAvailable";
    private static final String FUNCTION_INAPP_CHAT_RESET_MESSAGE_COUNTER = "resetMessageCounter";
    private static final String FUNCTION_INAPP_CHAT_SET_LANGUAGE = "setLanguage";
    private static final String FUNCTION_INAPP_CHAT_SET_UI_MODE = "setUIMode";
    private static final String FUNCTION_INAPP_CHAT_SEND_CONTEXTUAL_DATA = "sendContextualData";
    private static final String FUNCTION_INAPP_CHAT_SET_JWT = "setChatJwt";
    private static final String FUNCTION_INAPP_CHAT_SET_JWT_PROVIDER = "setChatJwtProvider";
    private static final String FUNCTION_INAPP_CHAT_SET_CUSTOMIZATION = "setChatCustomization";
    private static final String FUNCTION_INAPP_CHAT_SET_WIDGET_THEME = "setWidgetTheme";
    private static final String FUNCTION_INAPP_CHAT_SET_EXCEPTION_HANDLER = "setChatExceptionHandler";

    private static final String EVENT_INAPP_CHAT_UNREAD_MESSAGE_COUNTER_UPDATED = "inAppChat.unreadMessageCounterUpdated";
    private static final String EVENT_INAPP_CHAT_AVAILABILITY_UPDATED = "inAppChat.availabilityUpdated";
    private static final String EVENT_INAPP_CHAT_REQUEST_JWT = "inAppChat.internal.jwtRequested";
    private static final String EVENT_INAPP_CHAT_EXCEPTION_RECEIVED = "inAppChat.internal.exceptionReceived";

    private static final Map<String, String> broadcastEventMap = new HashMap<String, String>() {{
        put(Event.TOKEN_RECEIVED.getKey(), EVENT_TOKEN_RECEIVED);
        put(Event.REGISTRATION_CREATED.getKey(), EVENT_REGISTRATION_UPDATED);
        put(Event.INSTALLATION_UPDATED.getKey(), EVENT_INSTALLATION_UPDATED);
        put(Event.USER_UPDATED.getKey(), EVENT_USER_UPDATED);
        put(Event.PERSONALIZED.getKey(), EVENT_PERSONALIZED);
        put(Event.DEPERSONALIZED.getKey(), EVENT_DEPERSONALIZED);
        put(InteractiveEvent.NOTIFICATION_ACTION_TAPPED.getKey(), EVENT_NOTIFICATION_ACTION_TAPPED);
        put(InAppChatEvent.UNREAD_MESSAGES_COUNTER_UPDATED.getKey(), EVENT_INAPP_CHAT_UNREAD_MESSAGE_COUNTER_UPDATED);
        put(InAppChatEvent.IN_APP_CHAT_AVAILABILITY_UPDATED.getKey(), EVENT_INAPP_CHAT_AVAILABILITY_UPDATED);
    }};

    private static final Map<String, String> messageBroadcastEventMap = new HashMap<String, String>() {{
        put(Event.MESSAGE_RECEIVED.getKey(), EVENT_MESSAGE_RECEIVED);
        put(Event.NOTIFICATION_TAPPED.getKey(), EVENT_NOTIFICATION_TAPPED);
    }};

    private static final Map<SuccessPending, String> depersonalizeStates = new HashMap<SuccessPending, String>() {{
        put(SuccessPending.Pending, "pending");
        put(SuccessPending.Success, "success");
    }};

    private static volatile CallbackContext libraryEventReceiver = null;

    private final CordovaCallContext initContext = new CordovaCallContext();
    private final CordovaCallContext showErrorDialogContext = new CordovaCallContext();
    private static CallbackContext registerForAndroidPermissionContext;
    private final ChatJwtCallbackHolder chatJwtCallbackHolder = new ChatJwtCallbackHolder();

    private static final BroadcastReceiver commonLibraryBroadcastReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            String event = broadcastEventMap.get(intent.getAction());
            if (event == null) {
                return;
            }

            if (InteractiveEvent.NOTIFICATION_ACTION_TAPPED.getKey().equals(intent.getAction())) {
                Message message = Message.createFrom(intent.getExtras());
                NotificationAction notificationAction = NotificationAction.createFrom(intent.getExtras());
                if (libraryEventReceiver != null) {
                    sendCallbackEvent(event, libraryEventReceiver, MessageJson.toJSON(message), notificationAction.getId(), notificationAction.getInputText());
                }
                return;
            }

            if (Event.INSTALLATION_UPDATED.getKey().equals(intent.getAction())) {
                if (libraryEventReceiver != null) {
                    JSONObject updatedInstallation = InstallationJson.toJSON(Installation.createFrom(intent.getExtras()));
                    sendCallbackEvent(event, libraryEventReceiver, updatedInstallation);
                }
                return;
            }

            if (Event.USER_UPDATED.getKey().equals(intent.getAction()) || Event.PERSONALIZED.getKey().equals(intent.getAction())) {
                if (libraryEventReceiver != null) {
                    JSONObject updatedUser = UserJson.toJSON(User.createFrom(intent.getExtras()));
                    sendCallbackEvent(event, libraryEventReceiver, updatedUser);
                }
                return;
            }

            Object data = null;
            if (Event.TOKEN_RECEIVED.getKey().equals(intent.getAction())) {
                data = intent.getStringExtra(BroadcastParameter.EXTRA_CLOUD_TOKEN);
            } else if (Event.REGISTRATION_CREATED.getKey().equals(intent.getAction())) {
                data = intent.getStringExtra(BroadcastParameter.EXTRA_INFOBIP_ID);
            } else if (InAppChatEvent.UNREAD_MESSAGES_COUNTER_UPDATED.getKey().equals(intent.getAction())) {
                data = intent.getIntExtra(BroadcastParameter.EXTRA_UNREAD_CHAT_MESSAGES_COUNT, 0);
            } else if (InAppChatEvent.IN_APP_CHAT_AVAILABILITY_UPDATED.getKey().equals(intent.getAction())) {
                data = intent.getBooleanExtra(BroadcastParameter.EXTRA_IS_CHAT_AVAILABLE, false);
            }

            if (libraryEventReceiver != null) {
                if (data == null) {
                    sendCallbackEvent(event, libraryEventReceiver);
                } else {
                    sendCallbackEvent(event, libraryEventReceiver, data);
                }
            }
        }
    };

    private static class Configuration {

        class AndroidConfiguration {
            String notificationIcon;
            String notificationChannelId;
            String notificationChannelName;
            String notificationSound;
            boolean multipleNotifications;
            String notificationAccentColor;
            boolean withBannerForegroundNotificationsEnabled;
//            FirebaseOptions firebaseOptions;
            boolean appManagedFcmTokenLifecycle;
        }

        class PrivacySettings {
            boolean userDataPersistingDisabled;
            boolean carrierInfoSendingDisabled;
            boolean systemInfoSendingDisabled;
        }

        class Action {
            String identifier;
            String title;
            boolean foreground;
            boolean moRequired;
            String icon;
            String textInputPlaceholder;
        }

        class Category {
            String identifier;
            List<Action> actions;
        }

        AndroidConfiguration android;
        String applicationCode;
        boolean inAppChatEnabled;
        boolean inAppChatPushNavigationEnabled;
        boolean fullFeaturedInAppsEnabled;
        Map<String, ?> messageStorage;
        boolean defaultMessageStorage;
        boolean loggingEnabled;
        String cordovaPluginVersion = "unknown";
        PrivacySettings privacySettings = new PrivacySettings();
        List<Category> notificationCategories = new ArrayList<Category>();
        String userDataJwt;
        List<String> trustedDomains;
    }

    private static class CordovaCallContext {
        JSONArray args;
        CallbackContext callbackContext;

        void reset() {
            args = null;
            callbackContext = null;
        }

        boolean isValid() {
            return args != null || callbackContext != null;
        }
    }

    public static class MessageActionReceiver extends BroadcastReceiver {

        @Override
        public void onReceive(Context context, Intent intent) {
            String event = messageBroadcastEventMap.get(intent.getAction());
            if (event == null) {
                CordovaLogger.w(TAG, "Cannot process event for broadcast: " + intent.getAction());
                return;
            }

            JSONObject message = MessageJson.bundleToJSON(intent.getExtras());
            if (libraryEventReceiver == null) {
                CacheManager.saveEvent(context, event, message);
                return;
            }

            sendCallbackEvent(event, libraryEventReceiver, message);
        }
    }

    @Override
    public void onRequestPermissionResult(int requestCode, String[] permissions, int[] grantResults) throws JSONException {
        if (requestCode == REQ_CODE_POST_NOTIFICATIONS) {
            if (registerForAndroidPermissionContext == null) {
                CordovaLogger.e(TAG, "Callback context was null for POST_NOTIFICATIONS permission");
                return;
            }
            if (!cordova.hasPermission(Manifest.permission.POST_NOTIFICATIONS)) {
                sendCallbackError(registerForAndroidPermissionContext, "POST_NOTIFICATIONS is not granted");
                return;
            }
        }

        if (requestCode != REQ_CODE_LOC_PERMISSION_FOR_INIT) {
            return;
        }

        if (!cordova.hasPermission(Manifest.permission.ACCESS_FINE_LOCATION)) {
            sendCallbackError(initContext.callbackContext, "ACCESS_FINE_LOCATION is not granted, cannot initialize");
            return;
        }

        if (!initContext.isValid()) {
            CordovaLogger.e(TAG, "Initialization context is not valid, cannot complete initialization");
            return;
        }

        init(initContext.args, initContext.callbackContext);
        initContext.reset();
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, Intent intent) {
        if (requestCode != REQ_CODE_RESOLVE_GOOGLE_ERROR) {
            return;
        }

        if (!showErrorDialogContext.isValid()) {
            CordovaLogger.e(TAG, "Show dialog context is invalid, cannot forward information to Cordova");
            return;
        }

        CallbackContext callbackContext = showErrorDialogContext.callbackContext;
        showErrorDialogContext.reset();

        ApiAvailability apiAvailability = new ApiAvailability();
        if (!apiAvailability.isServicesAvailable(cordova.getActivity())) {
            try {
                showDialogForError(new JSONArray(Collections.singletonList(
                        apiAvailability.checkServicesStatus(cordova.getActivity())
                )), callbackContext);
            } catch (JSONException e) {
                sendCallbackError(callbackContext, e.getMessage());
            }
            return;
        }

        sendCallbackSuccess(callbackContext);
    }

    @Override
    public void onDestroy() {
        libraryEventReceiver = null;
        LocalBroadcastManager.getInstance(cordova.getActivity()).unregisterReceiver(commonLibraryBroadcastReceiver);
    }

    @Override
    public boolean execute(String action, JSONArray args, CallbackContext callbackContext) throws JSONException {

        CordovaLogger.d(TAG, "execute: " + action + " args: " + args.toString());

        if (FUNCTION_INIT.equals(action)) {
            init(args, callbackContext);
            return true;
        } else if (FUNCTION_REGISTER_RECEIVER.equals(action)) {
            registerReceiver(callbackContext);
            return true;
        } else if (FUNCTION_SAVE_USER.equals(action)) {
            saveUser(args, callbackContext);
            return true;
        } else if (FUNCTION_FETCH_USER.equals(action)) {
            fetchUser(callbackContext);
            return true;
        } else if (FUNCTION_GET_USER.equals(action)) {
            getUser(callbackContext);
            return true;
        } else if (FUNCTION_SAVE_INSTALLATION.equals(action)) {
            saveInstallation(args, callbackContext);
            return true;
        } else if (FUNCTION_FETCH_INSTALLATION.equals(action)) {
            fetchInstallation(callbackContext);
            return true;
        } else if (FUNCTION_GET_INSTALLATION.equals(action)) {
            getInstallation(callbackContext);
            return true;
        } else if (FUNCTION_PERSONALIZE.equals(action)) {
            personalize(args, callbackContext);
            return true;
        } else if (FUNCTION_DEPERSONALIZE.equals(action)) {
            depersonalize(callbackContext);
            return true;
        } else if (FUNCTION_DEPERSONALIZE_INSTALLATION.equals(action)) {
            depersonalizeInstallation(args, callbackContext);
            return true;
        } else if (FUNCTION_SET_INSTALLATION_AS_PRIMARY.equals(action)) {
            setInstallationAsPrimary(args, callbackContext);
            return true;
        } else if (FUNCTION_MARK_MESSAGES_SEEN.equals(action)) {
            markMessagesSeen(args, callbackContext);
            return true;
        } else if (FUNCTION_SHOW_DIALOG_FOR_ERROR.equals(action)) {
            showDialogForError(args, callbackContext);
            return true;
        } else if (FUNCTION_MESSAGESTORAGE_REGISTER.equals(action)) {
            MessageStoreAdapter.register(cordova.getActivity(), args, callbackContext);
            return true;
        } else if (FUNCTION_MESSAGESTORAGE_UNREGISTER.equals(action)) {
            MessageStoreAdapter.unregister(args);
            return true;
        } else if (FUNCTION_MESSAGESTORAGE_FINDALL_RESULT.equals(action)) {
            MessageStoreAdapter.findAllJSResult(args);
            return true;
        } else if (FUNCTION_DEF_MESSAGESTORAGE_FIND.equals(action)) {
            defaultMessageStorage_find(args, callbackContext);
            return true;
        } else if (FUNCTION_DEF_MESSAGESTORAGE_FINDALL.equals(action)) {
            defaultMessageStorage_findAll(callbackContext);
            return true;
        } else if (FUNCTION_DEF_MESSAGESTORAGE_DELETE.equals(action)) {
            defaultMessageStorage_delete(args, callbackContext);
            return true;
        } else if (FUNCTION_DEF_MESSAGESTORAGE_DELETEALL.equals(action)) {
            defaultMessageStorage_deleteAll(callbackContext);
            return true;
        } else if (FUNCTION_SUBMIT_EVENT_IMMEDIATELY.equals(action)) {
            submitEventImmediately(args, callbackContext);
            return true;
        } else if (FUNCTION_SUBMIT_EVENT.equals(action)) {
            submitEvent(args, callbackContext);
            return true;
        } else if (FUNCTION_INAPP_CHAT_SHOW.equals(action)) {
            showInAppChat(args, callbackContext);
            return true;
        } else if (FUNCTION_INAPP_CHAT_GET_MESSAGE_COUNTER.equals(action)) {
            getMessageCounter(args, callbackContext);
            return true;
        } else if (FUNCTION_INAPP_CHAT_IS_AVAILABLE.equals(action)) {
            isChatAvailable(args, callbackContext);
            return true;
        } else if (FUNCTION_INAPP_CHAT_RESET_MESSAGE_COUNTER.equals(action)) {
            resetMessageCounter(args, callbackContext);
            return true;
        } else if (FUNCTION_INAPP_CHAT_SET_LANGUAGE.equals(action)) {
            setLanguage(args, callbackContext);
            return true;
        } else if (FUNCTION_INAPP_CHAT_SET_UI_MODE.equals(action)) {
            setUIMode(args, callbackContext);
            return true;
        } else if (FUNCTION_INAPP_CHAT_SEND_CONTEXTUAL_DATA.equals(action)) {
            sendContextualData(args, callbackContext);
            return true;
        } else if (FUNCTION_INAPP_CHAT_SET_JWT_PROVIDER.equals(action)) {
            setChatJwtProvider(args, callbackContext);
            return true;
        } else if (FUNCTION_INAPP_CHAT_SET_JWT.equals(action)) {
            setChatJwt(args, callbackContext);
            return true;
        } else if (FUNCTION_INAPP_CHAT_SET_CUSTOMIZATION.equals(action)) {
            setChatCustomization(args, callbackContext);
            return true;
        } else if (FUNCTION_INAPP_CHAT_SET_EXCEPTION_HANDLER.equals(action)) {
            setChatExceptionHandler(args, callbackContext);
            return true;
        } else if (FUNCTION_INAPP_CHAT_SET_WIDGET_THEME.equals(action)) {
            setWidgetTheme(args, callbackContext);
            return true;
        } else if (FUNCTION_REGISTER_FOR_POST_NOTIFICATIONS.equals(action)) {
            registerForAndroidRemoteNotifications(args, callbackContext);
            return true;
        } else if (FUNCTION_MOBILE_FETCH_INBOX.equals(action)) {
            fetchInboxMessages(args, callbackContext);
            return true;
        } else if (FUNCTION_MOBILE_FETCH_INBOX_WITHOUT_TOKEN.equals(action)) {
            fetchInboxMessagesWithoutToken(args, callbackContext);
            return true;
        } else if (FUNCTION_MOBILE_INBOX_SET_SEEN.equals(action)) {
            setInboxMessagesSeen(args, callbackContext);
            return true;
        } else if (FUNCTION_MOBILE_INBOX_DELETE.equals(action)) {
            deleteInboxMessages(args, callbackContext);
            return true;
        } else if (FUNCTION_MOBILE_INBOX_DELETE_WITHOUT_TOKEN.equals(action)) {
            deleteInboxMessagesWithoutToken(args, callbackContext);
            return true;
        } else if (FUNCTION_SET_USER_DATA_JWT.equals(action)) {
            setJwtSupplier(args, callbackContext);
            return true;
        } else if (FUNCTION_CLEANUP.equals(action)) {
            cleanup(callbackContext);
            return true;
        } else if (FUNCTION_ENABLE_PLATFORM_NATIVE_LOGGING.equals(action)) {
            togglePlatformNativeLogging(true, callbackContext);
            return true;
        }

        return false;
    }


    private void init(JSONArray args, final CallbackContext callbackContext) throws JSONException {
        final Configuration configuration = resolveConfiguration(args);

        final Application context = cordova.getActivity().getApplication();

        //Opening the application by the deeplink
        final Intent intent = cordova.getActivity().getIntent();
        if (intent != null && intent.getDataString() != null) {
            sendCallbackEvent(EVENT_DEEPLINK, libraryEventReceiver, intent.getDataString());
        }

        togglePlatformNativeLogging(configuration.loggingEnabled, null);

        PreferenceHelper.saveString(context, MobileMessagingProperty.SYSTEM_DATA_VERSION_POSTFIX, "cordova " + configuration.cordovaPluginVersion);

        MobileMessaging.Builder builder = new MobileMessaging.Builder(context)
                .withoutRegisteringForRemoteNotifications()
                .withApplicationCode(configuration.applicationCode);

        // Set on every init so an omitted option resets a previously enabled value.
        configureAppManagedFcmTokenLifecycle(builder, configuration.android != null
                && configuration.android.appManagedFcmTokenLifecycle);

        if (configuration.privacySettings.userDataPersistingDisabled) {
            builder.withoutStoringUserData();
        }
        if (configuration.privacySettings.carrierInfoSendingDisabled) {
            builder.withoutCarrierInfo();
        }
        if (configuration.privacySettings.systemInfoSendingDisabled) {
            builder.withoutSystemInfo();
        }
        if (configuration.messageStorage != null) {
            builder.withMessageStore(MessageStoreAdapter.class);
        } else if (configuration.defaultMessageStorage) {
            builder.withMessageStore(SQLiteMessageStore.class);
        }
        if (configuration.fullFeaturedInAppsEnabled) {
            builder.withFullFeaturedInApps();
        }

        if (configuration.android != null) {
            NotificationSettings.Builder notificationBuilder = new NotificationSettings.Builder(context);
            if (configuration.android.notificationIcon != null) {
                int resId = getResId(context.getResources(), configuration.android.notificationIcon, context.getPackageName());
                if (resId != 0) {
                    notificationBuilder.withDefaultIcon(resId);
                }
            }
            if (configuration.android.multipleNotifications) {
                notificationBuilder.withMultipleNotifications();
            }
            if (configuration.android.notificationAccentColor != null) {
                int color = Color.parseColor(configuration.android.notificationAccentColor);
                notificationBuilder.withColor(color);
            }
            if (configuration.android.notificationChannelId != null && !configuration.android.notificationChannelId.isEmpty()
                    && configuration.android.notificationChannelName != null && !configuration.android.notificationChannelName.isEmpty()
                    && configuration.android.notificationSound != null && !configuration.android.notificationSound.isEmpty()) {
                builder.withCustomNotificationChannel(configuration.android.notificationChannelId,
                        configuration.android.notificationChannelName,
                        configuration.android.notificationSound);
            }
            if (configuration.android.withBannerForegroundNotificationsEnabled) {
                builder.withBannerForegroundNotifications();
            }

            builder.withDisplayNotification(notificationBuilder.build());
            //TODO:
//            if (configuration.android.firebaseOptions != null) {
//                builder.withFirebaseOptions(configuration.android.firebaseOptions);
//            }

        }

        builder.withJwtSupplier(() -> configuration.userDataJwt);

        if (configuration.trustedDomains != null && !configuration.trustedDomains.isEmpty()) {
            builder.withTrustedDomains(new HashSet<>(configuration.trustedDomains));
        }

        // Checking do we need to migrate data saved with old cryptor,
        // if withCryptorMigration project ext property is set, ECBCryptorImpl class will exist.
        Cryptor cryptor = null;
        try {
            Class cls = Class.forName("org.infobip.mobile.messaging.cryptor.ECBCryptorImpl");
            cryptor = (Cryptor) cls.getDeclaredConstructor(String.class).newInstance(DeviceInformation.getDeviceID(context));
        } catch (Exception e) {
            CordovaLogger.d(TAG, "Will not migrate cryptor: " + Log.getStackTraceString(e));
        }
        if (cryptor != null) {
            builder.withCryptorMigration(cryptor);
        }

        builder.build(new MobileMessaging.InitListener() {
            @SuppressLint("MissingPermission")
            @Override
            public void onSuccess() {

                NotificationCategory categories[] = notificationCategoriesFromConfiguration(configuration.notificationCategories);
                if (categories.length > 0) {
                    MobileInteractive.getInstance(cordova.getActivity().getApplication()).setNotificationCategories(categories);
                }

                // init method is called from WebView when activity is running
                // so we can safely claim that we are in foreground
                setForeground();

                if (callbackContext != null) {
                    sendCallbackSuccessKeepCallback(callbackContext);
                }
            }

            @Override
            public void onError(InternalSdkError e, @Nullable Integer googleErrorCode) {
                if (callbackContext != null) {
                    sendCallbackError(callbackContext, e.get(), googleErrorCode);
                } else {
                    CordovaLogger.e(TAG, "Cannot start SDK: " + e.get() + " errorCode: " + googleErrorCode);
                }
            }
        });

        if (configuration.inAppChatEnabled) {
            InAppChat chat = InAppChat.getInstance(context);
            chat.activate();
            chat.setPushNavigationEnabled(configuration.inAppChatPushNavigationEnabled);
        }
    }

    private static void configureAppManagedFcmTokenLifecycle(MobileMessaging.Builder builder, boolean enabled) {
        try {
            // The FCM SDK exposes this option; the Huawei SDK 9.6.0 does not.
            builder.getClass().getMethod("withAppManagedFcmTokenLifecycle", boolean.class)
                    .invoke(builder, enabled);
        } catch (NoSuchMethodException e) {
            if (enabled) {
                CordovaLogger.w(TAG, "appManagedFcmTokenLifecycle is not supported by this native SDK variant");
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot configure app-managed FCM token lifecycle", e);
        }
    }

    /**
     * Gets resource ID
     *
     * @param res         the resources where to look for
     * @param resPath     the name of the resource
     * @param packageName name of the package where the resource should be searched for
     * @return resource identifier or 0 if not found
     */
    private int getResId(Resources res, String resPath, String packageName) {
        int resId = res.getIdentifier(resPath, "mipmap", packageName);
        if (resId == 0) {
            resId = res.getIdentifier(resPath, "drawable", packageName);
        }
        if (resId == 0) {
            resId = res.getIdentifier(resPath, "raw", packageName);
        }

        return resId;
    }

    private void setForeground() {
        ActivityLifecycleMonitor monitor = MobileMessagingCore
                .getInstance(cordova.getActivity().getApplicationContext())
                .getActivityLifecycleMonitor();
        if (monitor != null) {
            monitor.onActivityResumed(cordova.getActivity());
        }
    }

    private void registerReceiver(final CallbackContext callbackContext) {

        IntentFilter intentFilter = new IntentFilter();
        for (String action : broadcastEventMap.keySet()) {
            intentFilter.addAction(action);
        }

        libraryEventReceiver = callbackContext;

        LocalBroadcastManager.getInstance(cordova.getActivity()).registerReceiver(commonLibraryBroadcastReceiver, intentFilter);

        CacheManager.cleanupOldEventsFromPersistedCache(cordova.getActivity());
        for (CacheManager.Event event : CacheManager.loadEvents(cordova.getActivity())) {
            sendCallbackEvent(event.type, callbackContext, event.object);
        }
    }

    private void saveUser(JSONArray args, final CallbackContext callbackContext) throws JSONException {
        try {
            final User user = UserJson.resolveUser(args.getJSONObject(0));
            runInBackground(new Runnable() {
                @Override
                public void run() {
                    mobileMessaging().saveUser(user, userResultListener(callbackContext));
                }
            });
        } catch (IllegalArgumentException exception) {
            sendCallbackError(callbackContext, exception.getMessage());
        }
    }

    private void fetchUser(final CallbackContext callbackContext) {
        runInBackground(new Runnable() {
            @Override
            public void run() {
                mobileMessaging().fetchUser(userResultListener(callbackContext));
            }
        });
    }

    @NonNull
    private MobileMessaging.ResultListener<User> userResultListener(final CallbackContext callbackContext) {
        return new MobileMessaging.ResultListener<User>() {
            @Override
            public void onResult(Result<User, MobileMessagingError> result) {
                if (result.isSuccess()) {
                    JSONObject json = UserJson.toJSON(result.getData());
                    sendCallbackSuccess(callbackContext, json);
                } else {
                    sendCallbackError(callbackContext, result.getError().getMessage(), result.getError().getCode());
                }
            }
        };
    }

    private void getUser(final CallbackContext callbackContext) {
        User user = mobileMessaging().getUser();
        JSONObject userJson = UserJson.toJSON(user);
        sendCallbackWithResult(callbackContext, new PluginResult(PluginResult.Status.OK, userJson));
    }

    private void saveInstallation(JSONArray args, final CallbackContext callbackContext) throws JSONException {
        final Installation installation = InstallationJson.resolveInstallation(args.getJSONObject(0));
        runInBackground(new Runnable() {
            @Override
            public void run() {
                mobileMessaging()
                        .saveInstallation(installation, installationResultListener(callbackContext));
            }
        });
    }

    private void fetchInstallation(final CallbackContext callbackContext) {
        runInBackground(new Runnable() {
            @Override
            public void run() {
                mobileMessaging().fetchInstallation(installationResultListener(callbackContext));
            }
        });
    }

    @NonNull
    private MobileMessaging.ResultListener<Installation> installationResultListener(final CallbackContext callbackContext) {
        return new MobileMessaging.ResultListener<Installation>() {
            @Override
            public void onResult(Result<Installation, MobileMessagingError> result) {
                if (result.isSuccess()) {
                    JSONObject json = InstallationJson.toJSON(result.getData());
                    sendCallbackSuccess(callbackContext, json);
                } else {
                    sendCallbackError(callbackContext, result.getError().getMessage());
                }
            }
        };
    }

    private void getInstallation(final CallbackContext callbackContext) {
        Installation installation = mobileMessaging().getInstallation();
        JSONObject installationJson = InstallationJson.toJSON(installation);
        sendCallbackWithResult(callbackContext, new PluginResult(PluginResult.Status.OK, installationJson));
    }

    private void personalize(JSONArray args, final CallbackContext callbackContext) throws JSONException {
        try {
            final PersonalizationCtx ctx = PersonalizationCtx.resolvePersonalizationCtx(args.getJSONObject(0));
            runInBackground(new Runnable() {
                @Override
                public void run() {
                    mobileMessaging().personalize(ctx.userIdentity, ctx.userAttributes, ctx.forceDepersonalize, ctx.keepAsLead, ctx.setDeviceAsPrimary, new MobileMessaging.ResultListener<User>() {
                        @Override
                        public void onResult(Result<User, MobileMessagingError> result) {
                            if (result.isSuccess()) {
                                JSONObject json = UserJson.toJSON(result.getData());
                                sendCallbackSuccess(callbackContext, json);
                            } else {
                                sendCallbackError(callbackContext, result.getError().getMessage(), result.getError().getCode());
                            }
                        }
                    });
                }
            });
        } catch (IllegalArgumentException exception) {
            sendCallbackError(callbackContext, exception.getMessage());
        }
    }

    private void depersonalize(final CallbackContext callbackContext) {
        runInBackground(new Runnable() {
            @Override
            public void run() {
                mobileMessaging().depersonalize(new MobileMessaging.ResultListener<SuccessPending>() {
                    @Override
                    public void onResult(Result<SuccessPending, MobileMessagingError> result) {
                        if (result.isSuccess()) {
                            mobileMessaging().setJwtSupplier(() -> null);
                            sendCallbackSuccess(callbackContext, depersonalizeStates.get(result.getData()));
                        } else {
                            sendCallbackError(callbackContext, result.getError().getMessage());
                        }
                    }
                });
            }
        });
    }

    private void depersonalizeInstallation(JSONArray args, final CallbackContext callbackContext) {
        String pushRegId = null;
        try {
            pushRegId = resolveStringParameter(args);
        } catch (Exception e) {
            sendCallbackError(callbackContext, "Empty data!!");
            return;
        }

        final String regId = pushRegId;
        runInBackground(new Runnable() {
            @Override
            public void run() {
                mobileMessaging().depersonalizeInstallation(regId, installationsResultListener(callbackContext));
            }
        });
    }

    private void setInstallationAsPrimary(JSONArray args, final CallbackContext callbackContext) {
        String pushRegId = null;
        Boolean isPrimary = null;
        try {
            pushRegId = resolveStringParameter(args);
            isPrimary = resolveBooleanParameterWithIndex(args, 1);
        } catch (Exception e) {
            sendCallbackError(callbackContext, "Empty data!!");
            return;
        }

        final String regId = pushRegId;
        final Boolean isPrimaryDevice = isPrimary;
        runInBackground(new Runnable() {
            @Override
            public void run() {
                mobileMessaging().setInstallationAsPrimary(regId, isPrimaryDevice, installationsResultListener(callbackContext));
            }
        });
    }

    @NonNull
    private MobileMessaging.ResultListener<List<Installation>> installationsResultListener(final CallbackContext callbackContext) {
        return new MobileMessaging.ResultListener<List<Installation>>() {
            @Override
            public void onResult(Result<List<Installation>, MobileMessagingError> result) {
                if (result.isSuccess()) {
                    JSONArray json = InstallationJson.toJSON(result.getData());
                    sendCallbackSuccess(callbackContext, json);
                } else {
                    sendCallbackError(callbackContext, result.getError().getMessage());
                }
            }
        };
    }

    private void markMessagesSeen(final JSONArray args, final CallbackContext callbackContext) throws JSONException {
        final String messageIds[] = resolveStringArray(args);
        runInBackground(new Runnable() {
            @Override
            public void run() {
                mobileMessaging().setMessagesSeen(messageIds);
                sendCallbackSuccess(callbackContext, args);
            }
        });
    }

    private void showDialogForError(final JSONArray args, final CallbackContext callbackContext) throws JSONException {
        final int errorCode = resolveIntParameter(args);
        ApiAvailability apiAvailability = new ApiAvailability();
        if (!apiAvailability.isUserResolvableError(errorCode)) {
            sendCallbackError(callbackContext, "Error code [" + errorCode + "] is not user resolvable");
            return;
        }

        showErrorDialogContext.args = args;
        showErrorDialogContext.callbackContext = callbackContext;

        cordova.setActivityResultCallback(MobileMessagingCordova.this);

        apiAvailability
                .getErrorDialog(
                        cordova.getActivity(),
                        errorCode,
                        REQ_CODE_RESOLVE_GOOGLE_ERROR,
                        new DialogInterface.OnCancelListener() {
                            @Override
                            public void onCancel(DialogInterface dialog) {
                                showErrorDialogContext.reset();
                                sendCallbackError(callbackContext, "Error dialog was cancelled by user");
                            }
                        })
                .show();
    }

    private void showInAppChat(final JSONArray args, final CallbackContext callbackContext) {
        InAppChat.getInstance(cordova.getActivity().getApplication()).inAppChatScreen().show();
    }

    private void getMessageCounter(final JSONArray args, final CallbackContext callbackContext) {
        sendCallbackWithResult(callbackContext, new PluginResult(PluginResult.Status.OK, InAppChat.getInstance(cordova.getActivity().getApplication()).getMessageCounter()));
    }

    private void resetMessageCounter(final JSONArray args, final CallbackContext callbackContext) {
        InAppChat.getInstance(cordova.getActivity().getApplication()).resetMessageCounter();
    }

    private void isChatAvailable(final JSONArray args, final CallbackContext callbackContext) {
        sendCallbackWithResult(callbackContext, new PluginResult(PluginResult.Status.OK, InAppChat.getInstance(cordova.getActivity().getApplication()).isChatAvailable()));
    }

    private void setUIMode(final JSONArray args, final CallbackContext callbackContext) {
        final String mode;
        try {
            mode = resolveStringParameter(args);
        } catch (Exception e) {
            CordovaLogger.e(TAG, "Could not retrieve chat UI mode from arguments", e);
            sendCallbackError(callbackContext, "Could not retrieve chat UI mode from arguments");
            return;
        }
        if (!"auto".equals(mode) && !"light".equals(mode) && !"dark".equals(mode)) {
            sendCallbackError(callbackContext, "Chat UI mode must be auto, light, or dark");
            return;
        }
        try {
            InAppChatUiMode inAppChatUiMode = InAppChatUiMode.valueOf(mode.toUpperCase(Locale.ROOT));
            InAppChat.getInstance(cordova.getActivity().getApplication()).setUiMode(inAppChatUiMode);
            callbackContext.success();
        } catch (Exception e) {
            sendCallbackError(callbackContext, "Cannot set in-app chat UI mode: " + e.getMessage());
        }
    }

    private void setLanguage(final JSONArray args, final CallbackContext callbackContext) {
        String language = null;
        try {
            language = resolveStringParameter(args);
        } catch (Exception e) {
            sendCallbackError(callbackContext, "Could not retrieve locale string from arguments");
            return;
        }
        LivechatWidgetLanguage widgetLanguage = LivechatWidgetLanguage.findLanguageOrDefault(language);
        InAppChat.getInstance(cordova.getActivity().getApplication()).setLanguage(widgetLanguage);
    }

    private void sendContextualData(final JSONArray args, final CallbackContext callbackContext) {
        String data = null;
        boolean strategyFlag = false;
        try {
            data = resolveStringParameter(args);
            strategyFlag = resolveBooleanParameterWithIndex(args, 1);
        } catch (Exception e) {
            sendCallbackError(callbackContext, "Could not retrieve contextual data or multi-thread strategy flag from arguments");
            return;
        }

        MultithreadStrategy strategy = strategyFlag ? MultithreadStrategy.ALL : MultithreadStrategy.ACTIVE;
        InAppChat.getInstance(cordova.getActivity().getApplication()).sendContextualData(data, strategy);
    }

    /**
     * ChatJwtCallbackHolder is a helper class responsible for managing JWT requests
     * from the Java native to the JavaScript side. It supports asynchronous
     * JWT acquisition and delivers results (token or error) back to queued callbacks.
     */
    private static class ChatJwtCallbackHolder {

        private CordovaInterface cordova;
        private CallbackContext callbackContext;
        private final Queue<JwtCallback> queue = new ConcurrentLinkedQueue<>();
        private final AtomicBoolean awaitingJwtFromJs = new AtomicBoolean(false);

        private void sendRequestEvent() {
            if (callbackContext != null) {
                PluginResult requestResult = new PluginResult(PluginResult.Status.OK, EVENT_INAPP_CHAT_REQUEST_JWT);
                requestResult.setKeepCallback(true);
                callbackContext.sendPluginResult(requestResult);
            } else {
                CordovaLogger.e(TAG, "Callback context is null, cannot send request for JWT.");
            }
        }

        public void requestJwt(JwtCallback callback) {
            queue.add(callback);
            if (awaitingJwtFromJs.compareAndSet(false, true)) {
                sendRequestEvent();
            }
        }

        public void resumeWithJwt(String newJwt) {
            try {
                Runnable runnable = () -> {
                    JwtCallback callback = queue.poll();
                    if (callback != null) {
                        callback.onJwtReady(newJwt);
                    }
                    updateAwaitingState();
                };
                if (cordova != null && cordova.getActivity() != null) {
                    cordova.getActivity().runOnUiThread(runnable);
                } else {
                    CordovaLogger.w(TAG, "CordovaInterface of Activity is null, cannot resume with JWT value on UI thread.");
                    runnable.run();
                }
            } catch (Throwable t) {
                CordovaLogger.e(TAG, "Could not resume with JWT value " + newJwt, t);
            }
        }

        public void resumeWithError(Throwable throwable) {
            try {
                Runnable runnable = () -> {
                    JwtCallback callback = queue.poll();
                    if (callback != null) {
                        callback.onJwtError(throwable);
                    }
                    updateAwaitingState();
                };
                if (cordova != null && cordova.getActivity() != null) {
                    cordova.getActivity().runOnUiThread(runnable);
                } else {
                    CordovaLogger.w(TAG, "CordovaInterface of Activity is null, cannot resume with JWT error on UI thread.");
                    runnable.run();
                }
            } catch (Throwable t) {
                CordovaLogger.e(TAG, "Could not resume with JWT error " + throwable.getMessage(), t);
            }
        }

        private void updateAwaitingState() {
            if (queue.isEmpty()) {
                awaitingJwtFromJs.set(false);
            } else {
                awaitingJwtFromJs.set(true);
                sendRequestEvent();
            }
        }

        public CallbackContext getCallbackContext() {
            return callbackContext;
        }

        public void setCallbackContext(CallbackContext callbackContext) {
            this.callbackContext = callbackContext;
        }

        public CordovaInterface getCordova() {
            return cordova;
        }

        public void setCordova(CordovaInterface cordova) {
            this.cordova = cordova;
        }
    }

    private void setChatJwtProvider(final JSONArray args, final CallbackContext callbackContext) {
        //Keep the callback for multiple calls
        PluginResult pluginResult = new PluginResult(PluginResult.Status.NO_RESULT);
        pluginResult.setKeepCallback(true);
        callbackContext.sendPluginResult(pluginResult);

        //Setup ChatJwtCallbackHolder
        if (chatJwtCallbackHolder.getCallbackContext() == null) {
            chatJwtCallbackHolder.setCallbackContext(callbackContext);
        }
        if (chatJwtCallbackHolder.getCordova() == null) {
            chatJwtCallbackHolder.setCordova(cordova);
        }

        //Setup InAppChat JWT provider
        JwtProvider jwtProvider = callback -> {
            chatJwtCallbackHolder.requestJwt(callback);
        };
        InAppChat.getInstance(cordova.getActivity().getApplication()).setWidgetJwtProvider(jwtProvider);
    }

    private void setChatJwt(final JSONArray args, final CallbackContext callbackContext) {
        String jwt = null;
        try {
            jwt = resolveStringParameter(args);
        } catch (Exception e) {
            CordovaLogger.e(TAG, "Could not parse JWT argument: " + e.getMessage(), e);
        }

        if (jwt != null && !jwt.isEmpty()) {
            chatJwtCallbackHolder.resumeWithJwt(jwt);
        } else {
            chatJwtCallbackHolder.resumeWithError(new IllegalArgumentException("Provided chat JWT is null or empty."));
        }
    }

    private void setChatExceptionHandler(final JSONArray args, final CallbackContext callbackContext) {
        try {
            boolean isHandlerPresent = resolveBooleanParameter(args);
            if (isHandlerPresent) {
                InAppChat.getInstance(cordova.getActivity().getApplication()).inAppChatScreen().setErrorHandler(createErrorsHandler(callbackContext));
            } else {
                InAppChat.getInstance(cordova.getActivity().getApplication()).inAppChatScreen().setErrorHandler(null);
            }

            PluginResult pluginResult = new PluginResult(PluginResult.Status.NO_RESULT);
            pluginResult.setKeepCallback(true);
            callbackContext.sendPluginResult(pluginResult);
        } catch (Exception e) {
            sendCallbackError(callbackContext, "Could not set chat exception handler: " + e.getMessage());
        }
    }

    private InAppChatErrorsHandler createErrorsHandler(CallbackContext callbackContext) {
        return new InAppChatErrorsHandler() {
            @Override
            public boolean handleError(@NonNull InAppChatException exception) {
                try {
                    if (callbackContext != null) {
                        JSONObject payload = exception.toJSON();
                        payload.putOpt(EVENT_KEY_ID, EVENT_INAPP_CHAT_EXCEPTION_RECEIVED);
                        PluginResult requestResult = new PluginResult(PluginResult.Status.OK, payload);
                        requestResult.setKeepCallback(true);
                        callbackContext.sendPluginResult(requestResult);
                    } else {
                        CordovaLogger.e(TAG, "Callback context is null, cannot send in-app chat exception.");
                    }
                } catch (Exception e) {
                    CordovaLogger.e(TAG, "Cannot send in-app chat exception: " + e.getMessage(), e);
                }
                return true;
            }
        };
    }

    private PluginChatCustomization.DrawableLoader createDrawableLoader() {
        return new PluginChatCustomization.DrawableLoader() {

            @Override
            public @Nullable Drawable loadDrawable(@NonNull Context context, @Nullable String drawableSrc) {
                if (StringUtils.isNotBlank(drawableSrc)) {
                    return null;
                }
                try {
                    String assetPath = drawableSrc;
                    // If the path does not include a protocol, assume it's relative to assets/www/
                    if (!drawableSrc.contains("://")) {
                        assetPath = "www/" + drawableSrc;
                    }
                    AssetManager assetManager = context.getAssets();
                    InputStream inputStream = assetManager.open(assetPath);
                    return Drawable.createFromStream(inputStream, null);
                } catch (IOException e) {
                    CordovaLogger.e(TAG, "Failed to load drawable from asset: " + drawableSrc, e);
                    return null;
                }
            }
        };
    }
    
    private void setChatCustomization(JSONArray args, final CallbackContext callbackContext) {
        try {
            if (args.length() == 0 || args.isNull(0)) {
                sendCallbackError(callbackContext, "No customization data provided");
                return;
            }

            JSONObject jsonMap = args.getJSONObject(0);
            PluginChatCustomization customization = PluginChatCustomization.Companion.parseOrNull(jsonMap);

            if (customization != null) {
                cordova.getActivity().runOnUiThread(() -> {
                    InAppChatTheme theme = customization.createTheme(cordova.getActivity().getApplication(), createDrawableLoader());
                    InAppChat.getInstance(cordova.getActivity().getApplication()).setTheme(theme);
                });
                sendCallbackSuccessEmpty(callbackContext);
            } else {
                sendCallbackError(callbackContext, "Chat customization object is null or invalid.");
            }
        } catch (Exception e) {
            sendCallbackError(callbackContext, "Failed to set chat customization: " + e.getMessage());
        }
    }

    public void setWidgetTheme(final JSONArray args, CallbackContext callbackContext) {
        String widgetTheme = null;
        try {
            widgetTheme = resolveStringParameter(args);
        } catch (Exception e) {
            sendCallbackError(callbackContext, "Could not retrieve locale string from arguments");
            return;
        }
        if (widgetTheme != null) {
            InAppChat inAppChat = InAppChat.getInstance(cordova.getActivity().getApplication());
            inAppChat.setWidgetTheme(widgetTheme);
        }
    }

    private synchronized void defaultMessageStorage_find(JSONArray args, CallbackContext callbackContext) throws JSONException {
        Context context = cordova.getActivity();
        String messageId = resolveStringParameter(args);
        MessageStore messageStore = MobileMessaging.getInstance(context).getMessageStore();
        if (messageStore == null) {
            sendCallbackSuccessEmpty(callbackContext);
            return;
        }

        for (Message m : messageStore.findAll(context)) {
            if (messageId.equals(m.getMessageId())) {
                sendCallbackSuccess(callbackContext, MessageJson.toJSON(m));
                return;
            }
        }
        sendCallbackSuccessEmpty(callbackContext);
    }

    private synchronized void defaultMessageStorage_findAll(CallbackContext callbackContext) {
        Context context = cordova.getActivity();
        MessageStore messageStore = MobileMessaging.getInstance(context).getMessageStore();
        if (messageStore == null) {
            sendCallbackSuccess(callbackContext, new JSONArray());
            return;
        }
        List<Message> messages = messageStore.findAll(context);
        sendCallbackSuccess(callbackContext, MessageJson.toJSONArray(messages.toArray(new Message[messages.size()])));
    }

    private synchronized void defaultMessageStorage_delete(JSONArray args, CallbackContext callbackContext) throws JSONException {
        Context context = cordova.getActivity();
        String messageId = resolveStringParameter(args);
        MessageStore messageStore = MobileMessaging.getInstance(context).getMessageStore();
        if (messageStore == null) {
            sendCallbackSuccess(callbackContext);
            return;
        }

        List<Message> messagesToKeep = new ArrayList<Message>();
        for (Message m : messageStore.findAll(context)) {
            if (messageId.equals(m.getMessageId())) {
                continue;
            }
            messagesToKeep.add(m);
        }
        messageStore.deleteAll(context);
        messageStore.save(context, messagesToKeep.toArray(new Message[messagesToKeep.size()]));
        sendCallbackSuccess(callbackContext);
    }

    private synchronized void defaultMessageStorage_deleteAll(CallbackContext callbackContext) {
        Context context = cordova.getActivity();
        MessageStore messageStore = MobileMessaging.getInstance(context).getMessageStore();
        if (messageStore == null) {
            sendCallbackSuccess(callbackContext);
            return;
        }
        messageStore.deleteAll(context);
        sendCallbackSuccess(callbackContext);
    }

    private void submitEventImmediately(JSONArray args, final CallbackContext callbackContext) throws JSONException {
        final CustomEvent customEvent = resolveCustomEvent(args);
        runInBackground(new Runnable() {
            @Override
            public void run() {
                mobileMessaging().submitEvent(customEvent, new MobileMessaging.ResultListener<CustomEvent>() {
                    @Override
                    public void onResult(Result<CustomEvent, MobileMessagingError> result) {
                        if (result.isSuccess()) {
                            sendCallbackSuccess(callbackContext);
                        } else if (result.getError() != null) {
                            sendCallbackError(callbackContext, result.getError().getMessage());
                        }
                    }
                });
            }
        });
    }

    private void submitEvent(JSONArray args, CallbackContext callbackContext) throws JSONException {
        final CustomEvent customEvent = resolveCustomEvent(args);
        runInBackground(new Runnable() {
            @Override
            public void run() {
                mobileMessaging().submitEvent(customEvent);
            }
        });
    }

    @NonNull
    private static CustomEvent resolveCustomEvent(JSONArray args) throws JSONException {
        if (args.length() < 1 || args.getJSONObject(0) == null) {
            throw new IllegalArgumentException("Cannot resolve custom event from arguments");
        }

        return CustomEventJson.fromJSON(args.getJSONObject(0));
    }

    public void registerForAndroidRemoteNotifications(final JSONArray args, final CallbackContext callbackContext) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerForAndroidPermissionContext = callbackContext;
            cordova.requestPermission(this, REQ_CODE_POST_NOTIFICATIONS, Manifest.permission.POST_NOTIFICATIONS);
        }
    }

    /**
     * Custom Event data mapper for JSON conversion
     */
    private static class CustomEventJson extends CustomEvent {

        static CustomEvent fromJSON(JSONObject json) {
            CustomEvent customEvent = new CustomEvent();

            try {
                if (json.has(UserCustomEventAtts.definitionId)) {
                    customEvent.setDefinitionId(json.optString(UserCustomEventAtts.definitionId));
                }
            } catch (Exception e) {
                CordovaLogger.w(TAG, "Error when serializing CustomEvent object:" + Log.getStackTraceString(e));
            }

            try {
                if (json.has(UserCustomEventAtts.properties)) {
                    Type type = new TypeToken<Map<String, Object>>() {
                    }.getType();
                    Map<String, Object> properties = new JsonSerializer().deserialize(json.optString(UserCustomEventAtts.properties), type);
                    customEvent.setProperties(CustomAttributesMapper.customAttsFromBackend(properties));
                }
            } catch (Exception e) {
                CordovaLogger.w(TAG, "Error when serializing CustomEvent object:" + Log.getStackTraceString(e));
            }

            return customEvent;
        }
    }

    @NonNull
    private static Configuration resolveConfiguration(JSONArray args) throws JSONException {
        if (args.length() < 1 || args.getJSONObject(0) == null) {
            throw new IllegalArgumentException("Cannot resolve configuration from arguments");
        }

        Configuration config = new JsonSerializer().deserialize(args.getJSONObject(0).toString(), Configuration.class);
        if (config == null || config.applicationCode == null) {
            throw new IllegalArgumentException("Configuration is invalid");
        }

        return config;
    }

    @NonNull
    private static String[] resolveStringArray(JSONArray args) throws JSONException {
        if (args.length() < 1 || args.getString(0) == null) {
            throw new IllegalArgumentException("Cannot resolve string parameters from arguments");
        }

        String array[] = new String[args.length()];
        for (int i = 0; i < args.length(); i++) {
            array[i] = args.getString(i);
        }

        return array;
    }

    /**
     * Unlike {@link #resolveStringArray(JSONArray)}, allows an empty array and blank elements,
     * so that the native SDK validates them and reports its own error code.
     */
    @NonNull
    private static String[] toStringArray(JSONArray jsonArray) {
        String[] array = new String[jsonArray.length()];
        for (int i = 0; i < jsonArray.length(); i++) {
            // non-string elements (e.g. JSON null, which optString would turn into "null") become blank, same as on iOS
            Object element = jsonArray.opt(i);
            array[i] = element instanceof String ? (String) element : "";
        }
        return array;
    }

    /**
     * Non-string values (null, numbers, objects) become blank instead of being stringified,
     * so the native SDK rejects them with "20013", same as on iOS.
     */
    @NonNull
    private static String inboxStringArgument(JSONArray args, int index) {
        Object value = args.opt(index);
        return value instanceof String ? (String) value : "";
    }

    /**
     * Missing or null filter options mean "no filters"; any other non-object value is rejected
     * instead of being silently treated as "no filters".
     */
    @Nullable
    private static MobileInboxFilterOptions inboxFilterOptionsArgument(JSONArray args, int index) {
        if (args.isNull(index)) {
            return null;
        }
        Object value = args.opt(index);
        if (!(value instanceof JSONObject)) {
            throw new IllegalArgumentException("filterOptions must be an object or null");
        }
        return MobileInboxFilterOptionsJson.mobileInboxFilterOptionsFromJSON((JSONObject) value);
    }

    private void setInboxMessagesSeen(JSONArray args, final CallbackContext callbackContext) {
        try {
            String externalUserId = args.getString(0);
            String[] messageIds = resolveStringArray(args.getJSONArray(1));
            if (externalUserId == null || messageIds == null) {
                sendCallbackError(callbackContext, "Failed setting inbox messages as seen, invalid arguments");
                return;
            } else {
                runInBackground(new Runnable() {
                    @Override
                    public void run() {
                        MobileInbox.getInstance(cordova.getActivity().getApplication()).setSeen(externalUserId, messageIds, setSeenResultListener(callbackContext));
                    }
                });
            }
        } catch (Exception e) {
            sendCallbackError(callbackContext, "Failed setting inbox messages as seen " + e.getMessage());
        }
    }

    private static MobileMessaging.ResultListener<String[]> setSeenResultListener(CallbackContext callbackContext) {
        return new MobileMessaging.ResultListener<String[]>() {
            @Override
            public void onResult(Result<String[], MobileMessagingError> result) {
                if (result.isSuccess()) {
                    try {
                        sendCallbackSuccess(callbackContext, new JSONArray(result.getData()));
                    } catch (JSONException e) {
                        sendCallbackError(callbackContext, e.getMessage());
                    }
                } else {
                    sendCallbackError(callbackContext, result.getError().getMessage(), result.getError().getCode());
                }
            }
        };
    }

    private void fetchInboxMessages(JSONArray args, final CallbackContext callbackContext) {
        if (args.length() < 3) {
            sendCallbackError(callbackContext, "Failed fetching inbox messages, invalid number of arguments");
            return;
        }
        try {
            // getString would turn a JS null into "null", reject non-strings before sending anything, same as on iOS
            String token = args.opt(0) instanceof String ? args.getString(0) : null;
            String externalUserId = args.opt(1) instanceof String ? args.getString(1) : null;
            MobileInboxFilterOptions filterOptions = inboxFilterOptionsArgument(args, 2);
            if (externalUserId == null || token == null) {
                sendCallbackError(callbackContext, "Failed fetching inbox messages, invalid arguments");
                return;
            } else {
                runInBackground(new Runnable() {
                    @Override
                    public void run() {
                        MobileInbox.getInstance(cordova.getActivity().getApplication()).fetchInbox(token, externalUserId, filterOptions, inboxResultListener(callbackContext));
                    }
                });
            }
        } catch (Exception e) {
            sendCallbackError(callbackContext, e.getMessage());
        }
    }

    private void fetchInboxMessagesWithoutToken(JSONArray args, final CallbackContext callbackContext) {
        if (args.length() < 2) {
            sendCallbackError(callbackContext, "Failed fetching inbox messages, invalid number of arguments");
            return;
        }
        try {
            String externalUserId = args.opt(0) instanceof String ? args.getString(0) : null;
            MobileInboxFilterOptions filterOptions = inboxFilterOptionsArgument(args, 1);
            if (externalUserId == null) {
                sendCallbackError(callbackContext, "Failed fetching inbox messages, invalid arguments");
                return;
            } else {
                runInBackground(new Runnable() {
                    @Override
                    public void run() {
                        MobileInbox.getInstance(cordova.getActivity().getApplication()).fetchInbox(externalUserId, filterOptions, inboxResultListener(callbackContext));
                    }
                });
            }
        } catch (Exception e) {
            sendCallbackError(callbackContext, e.getMessage());
        }
    }

    @NonNull
    private MobileMessaging.ResultListener<Inbox> inboxResultListener(final CallbackContext callbackContext) {
        return new MobileMessaging.ResultListener<Inbox>() {
            @Override
            public void onResult(Result<Inbox, MobileMessagingError> result) {
                if (result.isSuccess()) {
                    JSONObject json = InboxMapper.toJSON(result.getData());
                    sendCallbackSuccess(callbackContext, json);
                } else {
                    sendCallbackError(callbackContext, result.getError().getMessage(), result.getError().getCode());
                }
            }
        };
    }

    private void deleteInboxMessages(JSONArray args, final CallbackContext callbackContext) {
        if (args.length() < 3) {
            sendCallbackError(callbackContext, "Failed deleting inbox messages, invalid number of arguments");
            return;
        }
        try {
            if (args.isNull(2)) {
                sendCallbackError(callbackContext, "Failed deleting inbox messages, invalid arguments");
                return;
            }
            String token = inboxStringArgument(args, 0);
            String externalUserId = inboxStringArgument(args, 1);
            String[] messageIds = toStringArray(args.getJSONArray(2));
            runInBackground(new Runnable() {
                @Override
                public void run() {
                    MobileInbox.getInstance(cordova.getActivity().getApplication()).deleteMessages(token, externalUserId, messageIds, deleteResultListener(callbackContext, messageIds));
                }
            });
        } catch (Exception e) {
            sendCallbackError(callbackContext, "Failed deleting inbox messages " + e.getMessage());
        }
    }

    private void deleteInboxMessagesWithoutToken(JSONArray args, final CallbackContext callbackContext) {
        if (args.length() < 2) {
            sendCallbackError(callbackContext, "Failed deleting inbox messages, invalid number of arguments");
            return;
        }
        try {
            if (args.isNull(1)) {
                sendCallbackError(callbackContext, "Failed deleting inbox messages, invalid arguments");
                return;
            }
            String externalUserId = inboxStringArgument(args, 0);
            String[] messageIds = toStringArray(args.getJSONArray(1));
            runInBackground(new Runnable() {
                @Override
                public void run() {
                    MobileInbox.getInstance(cordova.getActivity().getApplication()).deleteMessages(externalUserId, messageIds, deleteResultListener(callbackContext, messageIds));
                }
            });
        } catch (Exception e) {
            sendCallbackError(callbackContext, "Failed deleting inbox messages " + e.getMessage());
        }
    }

    private static MobileMessaging.ResultListener<Void> deleteResultListener(final CallbackContext callbackContext, final String[] messageIds) {
        return new MobileMessaging.ResultListener<Void>() {
            @Override
            public void onResult(Result<Void, MobileMessagingError> result) {
                if (result.isSuccess()) {
                    try {
                        sendCallbackSuccess(callbackContext, new JSONArray(messageIds));
                    } catch (JSONException e) {
                        sendCallbackError(callbackContext, e.getMessage());
                    }
                } else {
                    sendCallbackError(callbackContext, result.getError().getMessage(), result.getError().getCode());
                }
            }
        };
    }

    @NonNull
    private String resolveStringParameter(JSONArray args) throws JSONException {
        if (args.length() < 1 || args.isNull(0) || args.getString(0) == null) {
            throw new IllegalArgumentException("Cannot resolve string parameter from arguments");
        }

        return args.getString(0);
    }

    private int resolveIntParameter(JSONArray args) throws JSONException {
        if (args.length() < 1 || args.isNull(0)) {
            throw new IllegalArgumentException("Cannot resolve string parameter from arguments");
        }

        return args.getInt(0);
    }

    private boolean resolveBooleanParameter(JSONArray args) throws JSONException {
        return resolveBooleanParameterWithIndex(args, 0);
    }

    private boolean resolveBooleanParameterWithIndex(JSONArray args, int index) throws JSONException {
        if (args.length() < 1 || args.isNull(index)) {
            throw new IllegalArgumentException("Cannot resolve boolean parameter from arguments");
        }

        return args.getBoolean(index);
    }

    @SuppressWarnings("UnusedReturnValue")
    private static boolean sendCallbackEvent(String event, CallbackContext callback, Object object1, Object... objects) {
        if (event == null || object1 == null) {
            return false;
        }

        JSONArray parameters = new JSONArray();
        parameters.put(event);
        parameters.put(object1);
        for (Object o : objects) {
            parameters.put(o);
        }

        PluginResult pluginResult = new PluginResult(PluginResult.Status.OK, parameters);
        pluginResult.setKeepCallback(true);
        callback.sendPluginResult(pluginResult);
        return true;
    }

    @SuppressWarnings("UnusedReturnValue")
    private static boolean sendCallbackEvent(String event, CallbackContext callback) {
        if (event == null) {
            return false;
        }

        JSONArray parameters = new JSONArray();
        parameters.put(event);
        PluginResult pluginResult = new PluginResult(PluginResult.Status.OK, parameters);
        pluginResult.setKeepCallback(true);
        callback.sendPluginResult(pluginResult);
        return true;
    }

    private static void sendCallbackError(CallbackContext callback, String message) {
        sendCallbackError(callback, message, null);
    }

    private static void sendCallbackError(CallbackContext callback, String message, @Nullable Object errorCode) {
        JSONObject json = new JSONObject();
        try {
            json.put("description", message);
            json.put("code", errorCode == null ? null : String.valueOf(errorCode));
        } catch (JSONException e) {
            CordovaLogger.w(TAG, "Error when serializing error object:" + Log.getStackTraceString(e));
        }
        sendCallbackWithResult(callback, new PluginResult(PluginResult.Status.ERROR, json));
    }

    private static void sendCallbackSuccessKeepCallback(CallbackContext callback) {
        sendCallbackWithResult(callback, new PluginResult(PluginResult.Status.OK), true);
    }

    private static void sendCallbackSuccess(CallbackContext callback) {
        sendCallbackWithResult(callback, new PluginResult(PluginResult.Status.OK));
    }

    private static void sendCallbackSuccess(CallbackContext callback, boolean booleanParameter) {
        sendCallbackWithResult(callback, new PluginResult(PluginResult.Status.OK, booleanParameter));
    }

    private static void sendCallbackSuccess(CallbackContext callback, String stringParameter) {
        sendCallbackWithResult(callback, new PluginResult(PluginResult.Status.OK, stringParameter));
    }

    private static void sendCallbackSuccessEmpty(CallbackContext callback) {
        sendCallbackWithResult(callback, new PluginResult(PluginResult.Status.OK, (String) null));
    }

    private static void sendCallbackSuccess(CallbackContext callback, JSONArray objects) {
        sendCallbackWithResult(callback, new PluginResult(PluginResult.Status.OK, objects));
    }

    private static void sendCallbackSuccess(CallbackContext callback, JSONObject object) {
        sendCallbackWithResult(callback, new PluginResult(PluginResult.Status.OK, object));
    }

    private static void sendCallbackWithResult(CallbackContext context, PluginResult result, boolean... keepCallback) {
        result.setKeepCallback(keepCallback != null && keepCallback.length > 0 && keepCallback[0]);
        context.sendPluginResult(result);
    }

    private static void runInBackground(final Runnable runnable) {
        new AsyncTask<Void, Void, Void>() {

            @Override
            protected Void doInBackground(Void... params) {
                runnable.run();
                return null;
            }
        }.execute();
    }

    private MobileMessaging mobileMessaging() {
        return MobileMessaging.getInstance(cordova.getActivity().getApplicationContext());
    }

    /**
     * Converts notification categories in configuration into library format
     *
     * @param categories notification categories from cordova
     * @return library-understandable categories
     */
    @NonNull
    private NotificationCategory[] notificationCategoriesFromConfiguration(@NonNull List<Configuration.Category> categories) {
        NotificationCategory notificationCategories[] = new NotificationCategory[categories.size()];
        for (int i = 0; i < notificationCategories.length; i++) {
            Configuration.Category category = categories.get(i);
            notificationCategories[i] = new NotificationCategory(
                    category.identifier,
                    notificationActionsFromConfiguration(category.actions)
            );
        }
        return notificationCategories;
    }

    /**
     * Converts notification actions in configuration into library format
     *
     * @param actions notification actions from cordova
     * @return library-understandable actions
     */
    @NonNull
    private NotificationAction[] notificationActionsFromConfiguration(@NonNull List<Configuration.Action> actions) {
        NotificationAction notificationActions[] = new NotificationAction[actions.size()];
        for (int i = 0; i < notificationActions.length; i++) {
            Configuration.Action action = actions.get(i);
            notificationActions[i] = new NotificationAction.Builder()
                    .withId(action.identifier)
                    .withIcon(cordova.getActivity().getApplication(), action.icon)
                    .withTitleText(action.title)
                    .withBringingAppToForeground(action.foreground)
                    .withInput(action.textInputPlaceholder)
                    .withMoMessage(action.moRequired)
                    .build();
        }
        return notificationActions;
    }

    private void cleanup(final CallbackContext callbackContext) {
        runInBackground(new Runnable() {
            @Override
            public void run() {
                mobileMessaging().setJwtSupplier(() -> null);
                mobileMessaging().cleanup();
                sendCallbackSuccess(callbackContext, "success");
            }
        });
    }

    private void setJwtSupplier(final JSONArray args, final CallbackContext callbackContext) {
        try {
            String jwt = resolveStringParameter(args);
            if (jwt == null || jwt.isEmpty()) {
                mobileMessaging().setJwtSupplier(null);
            } else {
                mobileMessaging().setJwtSupplier(() -> jwt);
            }
        } catch (Exception e) {
            mobileMessaging().setJwtSupplier(null);
        }
    }

    private void togglePlatformNativeLogging(boolean enable, final CallbackContext callbackContext) {
        try {
            if (enable) {
                if (callbackContext != null) {
                    CordovaLogWriter writer = new CordovaLogWriter(callbackContext);
                    CordovaLogger.useCordovaConsole(writer);
                    MobileMessagingLogger.enforce();
                    MobileMessagingLogger.setWriter(writer);
                    PluginResult pluginResult = new PluginResult(PluginResult.Status.NO_RESULT);
                    pluginResult.setKeepCallback(true);
                    callbackContext.sendPluginResult(pluginResult);
                } else {
                    CordovaLogger.e(TAG, "Callback context is null, cannot enable platform native logging.");
                }
            } else {
                CordovaLogger.useNativeLogcat();
                MobileMessagingLogger.reset();
            }
        } catch (Exception e) {
            String state = enable ? "enable" : "disable";
            CordovaLogger.e(TAG, "Cannot " + state + " platform native logging: " + e.getMessage(), e);
        }
    }

    static class CacheManager {
        private static final String MESSAGES_KEY = TAG + ".cache.messages";
        private static final String EVENTS_KEY = TAG + ".cache.events";
        private static final Object cacheLock = new Object();

        private static final Object eventsCacheLock = new Object();
        private static final List<Event> eventsCache = new LinkedList<Event>();

        private static final Object messagesCacheLock = new Object();
        private static final List<Message> messagesCache = new LinkedList<Message>();

        static class Event {
            String type;
            JSONObject object;

            Event(String type, JSONObject object) {
                this.type = type;
                this.object = object;
            }

            @Override
            public String toString() {
                return type;
            }
        }

        private static void saveMessages(Context context, Message... messages) {
            synchronized (messagesCacheLock) {
                for (Message m : messages) {
                    messagesCache.add(m);
                }
            }
        }

        private static Message[] loadMessages(Context context) {
            List<Message> drained;
            synchronized (messagesCacheLock) {
                if (messagesCache.isEmpty()) {
                    return new Message[0];
                }
                drained = new ArrayList<Message>(messagesCache);
                messagesCache.clear();
            }
            return drained.toArray(new Message[drained.size()]);
        }

        private static void saveEvent(Context context, String event, JSONObject object) {
            synchronized (eventsCacheLock) {
                eventsCache.add(new Event(event, object));
            }
        }

        private static Event[] loadEvents(Context context) {
            List<Event> drained;
            synchronized (eventsCacheLock) {
                if (eventsCache.isEmpty()) {
                    return new Event[0];
                }
                drained = new ArrayList<Event>(eventsCache);
                eventsCache.clear();
            }
            return drained.toArray(new Event[drained.size()]);
        }

        private static void cleanupOldEventsFromPersistedCache(Context context) {
            SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(context);
            synchronized (cacheLock) {
                if (sp.contains(EVENTS_KEY)) {
                    sp.edit().remove(EVENTS_KEY).apply();
                }
            }
        }

        private static void cleanupOldMessagesFromPersistedCache(Context context) {
            SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(context);
            synchronized (cacheLock) {
                if (sp.contains(MESSAGES_KEY)) {
                    sp.edit().remove(MESSAGES_KEY).apply();
                }
            }
        }
    }

    /**
     * Message store adapter for JS layer
     */
    @SuppressWarnings("WeakerAccess")
    public static class MessageStoreAdapter implements MessageStore {

        private static final long SYNC_CALL_TIMEOUT_MS = 30000;
        private static final Map<String, CallbackContext> registeredCallbacks = new HashMap<String, CallbackContext>();
        private static final List<JSONArray> findAllResults = new LinkedList<JSONArray>();

        @SuppressWarnings("unused")
        public MessageStoreAdapter() {
            startJS();
        }

        @Override
        public List<Message> findAll(Context context) {
            return findAllJS();
        }

        @Override
        public long countAll(Context context) {
            return findAll(context).size();
        }

        @Override
        public void save(Context context, Message... messages) {
            if (!saveJS(messages)) {
                CordovaLogger.w(TAG, "JS storage not available yet, will cache");
                CacheManager.saveMessages(context, messages);
            }
        }

        @Override
        public void deleteAll(Context context) {
            CordovaLogger.e(TAG, "deleteAll is not implemented because it should not be called from within library");
        }

        static void register(Context context, JSONArray args, CallbackContext callbackContext) throws JSONException {
            if (args == null || args.getString(0) == null) {
                throw new IllegalArgumentException("No method provided with args");
            }

            String method = args.getString(0);
            synchronized (registeredCallbacks) {
                registeredCallbacks.put(method, callbackContext);
            }

            if (EVENT_MESSAGESTORAGE_SAVE.equals(method)) {
                CacheManager.cleanupOldMessagesFromPersistedCache(context);
                provideMessagesFromCache(context);
            }
        }

        private static void provideMessagesFromCache(Context context) {
            Message messages[] = CacheManager.loadMessages(context);
            if (messages.length == 0) {
                return;
            }

            if (saveJS(messages)) {
                CordovaLogger.d(TAG, "Saved " + messages.length + " messages from cache");
            } else {
                CacheManager.saveMessages(context, messages);
                CordovaLogger.w(TAG, "Cannot save messages from cache, postpone");
            }
        }

        static void unregister(JSONArray args) throws JSONException {
            if (args == null || args.getString(0) == null) {
                throw new IllegalArgumentException("No method provided with args");
            }

            String method = args.getString(0);
            synchronized (registeredCallbacks) {
                registeredCallbacks.remove(method);
            }
        }

        @SuppressWarnings("UnusedReturnValue")
        static boolean startJS() {
            CallbackContext callback;
            synchronized (registeredCallbacks) {
                callback = registeredCallbacks.get(EVENT_MESSAGESTORAGE_START);
            }
            if (callback == null) {
                return false;
            }

            sendCallback(callback, new PluginResult(PluginResult.Status.OK, EVENT_MESSAGESTORAGE_START));
            return true;
        }

        static List<Message> findAllJS() {
            CallbackContext callback;
            synchronized (registeredCallbacks) {
                callback = registeredCallbacks.get(EVENT_MESSAGESTORAGE_FIND_ALL);
            }
            if (callback == null) {
                return null;
            }

            synchronized (findAllResults) {
                findAllResults.clear();
                sendCallback(callback, new PluginResult(PluginResult.Status.OK, EVENT_MESSAGESTORAGE_FIND_ALL));
                try {
                    findAllResults.wait(SYNC_CALL_TIMEOUT_MS);
                    if (!findAllResults.isEmpty()) {
                        return MessageJson.resolveMessages(findAllResults.get(0));
                    }
                } catch (Exception e) {
                    CordovaLogger.e(TAG, "Cannot find messages: " + e);
                }
                return new ArrayList<Message>();
            }
        }

        static void findAllJSResult(JSONArray result) {
            synchronized (findAllResults) {
                findAllResults.add(result);
                findAllResults.notifyAll();
            }
        }

        static boolean saveJS(Message messages[]) {
            CallbackContext callback;
            synchronized (registeredCallbacks) {
                callback = registeredCallbacks.get(EVENT_MESSAGESTORAGE_SAVE);
            }
            if (callback == null) {
                return false;
            }
            sendCallback(callback, new PluginResult(PluginResult.Status.OK, MessageJson.toJSONArray(messages)));
            return true;
        }

        static void sendCallback(CallbackContext callbackContext, PluginResult pluginResult) {
            pluginResult.setKeepCallback(true);
            callbackContext.sendPluginResult(pluginResult);
        }
    }

}
