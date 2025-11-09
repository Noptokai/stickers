/*
 * Copyright (c) WhatsApp Inc. and its affiliates.
 * All rights reserved.
 *
 * This source code is licensed under the BSD-style license found in the
 * LICENSE file in the root directory of this source tree.
 */

package com.noptokai.stickers.provider;

import static com.noptokai.stickers.ui.viewmodel.StickerPackListViewModel.EXTRA_STICKER_PACK_LIST;
import static com.noptokai.stickers.ui.viewmodel.StickerPackViewModel.EXTRA_IMAGE;
import static com.noptokai.stickers.ui.viewmodel.StickerPackViewModel.EXTRA_STICKER_PACK;
import static com.noptokai.stickers.ui.viewmodel.StickerPackViewModel.EXTRA_STICKER_PACK_ID;
import static com.noptokai.stickers.usecase.FileStorageUseCase.NEW_STICKER_PACK_DIR;
import static com.noptokai.stickers.util.Constants.MIME_TYPE_PNG;
import static com.noptokai.stickers.util.Constants.MIME_TYPE_WEBP;

import android.content.ContentProvider;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.UriMatcher;
import android.content.res.AssetFileDescriptor;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.Bundle;
import android.os.ParcelFileDescriptor;
import android.text.TextUtils;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.noptokai.stickers.BuildConfig;
import com.noptokai.stickers.StickerApp;
import com.noptokai.stickers.config.AppContainer;
import com.noptokai.stickers.ui.viewmodel.uistate.ImageUiState;
import com.noptokai.stickers.ui.viewmodel.uistate.StickerUiState;
import com.noptokai.stickers.ui.viewmodel.uistate.StickerPackUiState;
import com.noptokai.stickers.ui.viewmodel.uistate.TrayImageUiState;
import com.noptokai.stickers.usecase.IFileStorageUseCase;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import lombok.Getter;


public class CustomStickerContentProvider extends ContentProvider {


    /**
     * Do not change the strings listed below, as these are used by WhatsApp. And changing these will break the interface between sticker app and WhatsApp.
     */
    public static final String STICKER_PACK_IDENTIFIER_IN_QUERY = "sticker_pack_identifier";
    public static final String STICKER_PACK_NAME_IN_QUERY = "sticker_pack_name";
    public static final String STICKER_PACK_PUBLISHER_IN_QUERY = "sticker_pack_publisher";
    public static final String STICKER_PACK_ICON_IN_QUERY = "sticker_pack_icon";
    public static final String ANDROID_APP_DOWNLOAD_LINK_IN_QUERY = "android_play_store_link";
    public static final String IOS_APP_DOWNLOAD_LINK_IN_QUERY = "ios_app_download_link";
    public static final String PUBLISHER_EMAIL = "sticker_pack_publisher_email";
    public static final String PUBLISHER_WEBSITE = "sticker_pack_publisher_website";
    public static final String PRIVACY_POLICY_WEBSITE = "sticker_pack_privacy_policy_website";
    public static final String LICENSE_AGREEMENT_WEBSITE = "sticker_pack_license_agreement_website";
    public static final String IMAGE_DATA_VERSION = "image_data_version";
    public static final String AVOID_CACHE = "whatsapp_will_not_cache_stickers";
    public static final String ANIMATED_STICKER_PACK = "animated_sticker_pack";

    public static final String STICKER_FILE_NAME_IN_QUERY = "sticker_file_name";
    public static final String STICKER_FILE_EMOJI_IN_QUERY = "sticker_emoji";
    public static final String STICKER_FILE_ACCESSIBILITY_TEXT_IN_QUERY = "sticker_accessibility_text";

    /**
     * Do not change the values in the UriMatcher because otherwise, WhatsApp will not be able to fetch the stickers from the ContentProvider.
     */
    private static UriMatcher MATCHER = new UriMatcher(UriMatcher.NO_MATCH);
    private static final String METADATA = "metadata";
    private static final int METADATA_CODE = 1;

    private static final int METADATA_CODE_FOR_SINGLE_PACK = 2;

    public static final String STICKERS = "stickers";
    private static final int STICKERS_CODE = 3;

    public static final String STICKERS_ASSET = "stickers_asset";
    private static final int STICKERS_ASSET_CODE = 4;

    private static final int STICKER_PACK_TRAY_ICON_CODE = 5;

    public static final String METHOD_INIT_OR_UPDATE = "initOrUpdate";
    public static final String METHOD_ADD_TEMP_IMG = "addTempImg";
    public static final String METHOD_UPDATE_STICKER_PACK = "updateStickerPack";
    private static final String AUTHORITY = BuildConfig.CONTENT_PROVIDER_AUTHORITY;

    private IFileStorageUseCase fileStorageUseCase;
    private boolean initialized;
    @Getter
    private List<StickerPackUiState> stickerPacks;


    @Override
    public boolean onCreate() {
        return true;
    }


    @Override
    public Cursor query(@NonNull Uri uri, @Nullable String[] projection, String selection,
                        String[] selectionArgs, String sortOrder) {
        final int code = MATCHER.match(uri);
        if (code == METADATA_CODE) {
            return getCursorForAllStickerPacks(uri);
        } else if (code == METADATA_CODE_FOR_SINGLE_PACK) {
            return getCursorForOneStickerPack(uri);
        } else if (code == STICKERS_CODE) {
            return getCursorForStickerPackStickers(uri);
        } else {
            throw new IllegalArgumentException("Unknown URI: " + uri);
        }
    }

    @Nullable
    @Override
    public AssetFileDescriptor openAssetFile(@NonNull Uri uri, @NonNull String mode) {
        final int matchCode = MATCHER.match(uri);
        if (matchCode == STICKERS_ASSET_CODE || matchCode == STICKER_PACK_TRAY_ICON_CODE) {
            return getImageAsset(uri);
        }
        return null;
    }

    @Override
    public String getType(@NonNull Uri uri) {
        final int matchCode = MATCHER.match(uri);
        return switch (matchCode) {
            case METADATA_CODE -> "vnd.android.cursor.dir/vnd." + AUTHORITY + "." + METADATA;
            case METADATA_CODE_FOR_SINGLE_PACK ->
                    "vnd.android.cursor.item/vnd." + AUTHORITY + "." + METADATA;
            case STICKERS_CODE -> "vnd.android.cursor.dir/vnd." + AUTHORITY + "." + STICKERS;
            case STICKERS_ASSET_CODE -> MIME_TYPE_WEBP;
            case STICKER_PACK_TRAY_ICON_CODE -> MIME_TYPE_PNG;
            default -> throw new IllegalArgumentException("Unknown URI: " + uri);
        };
    }

    @Override
    public Bundle call(@NonNull String method, String arg, Bundle extras) {
        switch (method) {
            case METHOD_INIT_OR_UPDATE ->
                    initOrUpdate(Objects.requireNonNull(extras.getParcelableArrayList(EXTRA_STICKER_PACK_LIST)));
            case METHOD_ADD_TEMP_IMG ->
                    addTempImage(Objects.requireNonNull(extras.getParcelable(EXTRA_IMAGE)), extras.getString(EXTRA_STICKER_PACK_ID));
            case METHOD_UPDATE_STICKER_PACK ->
                    updateStickerPack(Objects.requireNonNull(extras.getParcelable(EXTRA_STICKER_PACK)));
        }
        return null;
    }

    public static Uri getAssetUri(@NonNull String stickerPackId, @NonNull String fileName) {
        return new Uri.Builder()
                .scheme(ContentResolver.SCHEME_CONTENT)
                .authority(BuildConfig.CONTENT_PROVIDER_AUTHORITY)
                .appendPath(STICKERS_ASSET)
                .appendPath(stickerPackId)
                .appendPath(fileName)
                .build();
    }

    private void initOrUpdate(List<StickerPackUiState> stickerPacks) {
        if (!initialized) initialize();

        MATCHER = new UriMatcher(UriMatcher.NO_MATCH);
        //the call to get the metadata for the sticker packs.
        MATCHER.addURI(AUTHORITY, METADATA, METADATA_CODE);

        //the call to get the metadata for single sticker pack. * represent the id
        MATCHER.addURI(AUTHORITY, METADATA + "/*", METADATA_CODE_FOR_SINGLE_PACK);

        //gets the list of stickers for a sticker pack, * represent the id.
        MATCHER.addURI(AUTHORITY, STICKERS + "/*", STICKERS_CODE);

        for (StickerPackUiState stickerPack : stickerPacks) {
            addStickerPackAssetUris(stickerPack);
        }
        this.stickerPacks = stickerPacks;
    }

    private <T extends ImageUiState> void addTempImage(T image, String stickerPackId) {
        int assetCode;
        if (image instanceof TrayImageUiState) {
            assetCode = STICKER_PACK_TRAY_ICON_CODE;
        } else if (image instanceof StickerUiState) {
            assetCode = STICKERS_ASSET_CODE;
        } else {
            throw new IllegalArgumentException("Unknown image type");
        }
        MATCHER.addURI(AUTHORITY, STICKERS_ASSET + "/" + Objects.requireNonNullElse(stickerPackId, NEW_STICKER_PACK_DIR)
                + "/" + image.getFileName(), assetCode);
    }

    private void updateStickerPack(StickerPackUiState stickerPack) {
        addStickerPackAssetUris(stickerPack);
    }

    private void initialize() {
        AppContainer appContainer = ((StickerApp) appContext()).appContainer();
        fileStorageUseCase = appContainer.fileStorageUseCase();
        initialized = true;
    }

    private void addStickerPackAssetUris(@NonNull StickerPackUiState stickerPack) {
        MATCHER.addURI(AUTHORITY, STICKERS_ASSET + "/" + stickerPack.getIdentifier() + "/" + stickerPack.getTrayImage().getFileName(), STICKER_PACK_TRAY_ICON_CODE);
        for (StickerUiState sticker : stickerPack.getStickers()) {
            MATCHER.addURI(AUTHORITY, STICKERS_ASSET + "/" + stickerPack.getIdentifier() + "/" + sticker.getFileName(), STICKERS_ASSET_CODE);
        }
    }

    private Cursor getCursorForAllStickerPacks(@NonNull Uri uri) {
        return getStickerPackInfo(uri, getStickerPacks());
    }

    private Cursor getCursorForOneStickerPack(@NonNull Uri uri) {
        final String identifier = uri.getLastPathSegment();
        if (!TextUtils.isEmpty(identifier)) {
            for (StickerPackUiState stickerPack : getStickerPacks()) {
                if (identifier.equals(stickerPack.getIdentifier())) {
                    return getStickerPackInfo(uri, Collections.singletonList(stickerPack));
                }
            }
        }
        return getStickerPackInfo(uri, new ArrayList<>());
    }

    @NonNull
    private Cursor getStickerPackInfo(@NonNull Uri uri, @NonNull List<StickerPackUiState> stickerPacks) {
        MatrixCursor cursor = new MatrixCursor(
                new String[]{
                        STICKER_PACK_IDENTIFIER_IN_QUERY,
                        STICKER_PACK_NAME_IN_QUERY,
                        STICKER_PACK_PUBLISHER_IN_QUERY,
                        STICKER_PACK_ICON_IN_QUERY,
                        ANDROID_APP_DOWNLOAD_LINK_IN_QUERY,
                        IOS_APP_DOWNLOAD_LINK_IN_QUERY,
                        PUBLISHER_EMAIL,
                        PUBLISHER_WEBSITE,
                        PRIVACY_POLICY_WEBSITE,
                        LICENSE_AGREEMENT_WEBSITE,
                        IMAGE_DATA_VERSION,
                        AVOID_CACHE,
                        ANIMATED_STICKER_PACK
                });
        for (StickerPackUiState stickerPack : stickerPacks) {
            MatrixCursor.RowBuilder builder = cursor.newRow();
            builder.add(stickerPack.getIdentifier());
            builder.add(stickerPack.getName());
            builder.add(stickerPack.getPublisher());
            builder.add(stickerPack.getTrayImage().getFileName());
            builder.add(stickerPack.getAndroidPlayStoreLink());
            builder.add(stickerPack.getIosAppStoreLink());
            builder.add(stickerPack.getPublisherEmail());
            builder.add(stickerPack.getPublisherWebsite());
            builder.add(stickerPack.getPrivacyPolicyWebsite());
            builder.add(stickerPack.getLicenseAgreementWebsite());
            builder.add(stickerPack.getImageDataVersion());
            builder.add(stickerPack.isAvoidCache() ? 1 : 0);
            builder.add(stickerPack.isAnimatedStickerPack() ? 1 : 0);
        }
        cursor.setNotificationUri(appContext().getContentResolver(), uri);
        return cursor;
    }

    @NonNull
    private Cursor getCursorForStickerPackStickers(@NonNull Uri uri) {
        final String identifier = uri.getLastPathSegment();
        MatrixCursor cursor = new MatrixCursor(new String[]{STICKER_FILE_NAME_IN_QUERY, STICKER_FILE_EMOJI_IN_QUERY, STICKER_FILE_ACCESSIBILITY_TEXT_IN_QUERY});
        if (!TextUtils.isEmpty(identifier)) {
            for (StickerPackUiState stickerPack : getStickerPacks()) {
                if (identifier.equals(stickerPack.getIdentifier())) {
                    for (StickerUiState sticker : stickerPack.getStickers()) {
                        cursor.addRow(new Object[]{sticker.getFileName(), TextUtils.join(",", sticker.getEmojis()), sticker.getAccessibilityText()});
                    }
                }
            }
        }
        cursor.setNotificationUri(appContext().getContentResolver(), uri);
        return cursor;
    }

    private AssetFileDescriptor getImageAsset(@NonNull Uri uri) throws IllegalArgumentException {
        final List<String> pathSegments = uri.getPathSegments();
        if (pathSegments.size() != 3) {
            throw new IllegalArgumentException("path segments should be 3, uri is: " + uri);
        }
        String fileName = pathSegments.get(pathSegments.size() - 1);
        final String identifier = pathSegments.get(pathSegments.size() - 2);
        if (TextUtils.isEmpty(identifier)) {
            throw new IllegalArgumentException("id is empty, uri: " + uri);
        }
        if (TextUtils.isEmpty(fileName)) {
            throw new IllegalArgumentException("file name is empty, uri: " + uri);
        }
        return fetchFile(uri, fileName, identifier);
    }

    private AssetFileDescriptor fetchFile(@NonNull Uri uri, @NonNull String fileName, @NonNull final String identifier) {
        AssetFileDescriptor assetFileDescriptor = null;
        try {
            final File file = fileStorageUseCase.getFile(fileName, identifier);
            if (file != null) {
                assetFileDescriptor = new AssetFileDescriptor(ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY), 0, file.length());
            }
        } catch (IOException e) {
            Log.e(getClass().getSimpleName(), "IOException when getting asset file, uri:" + uri, e);
        }
        return assetFileDescriptor;
    }

    @NonNull
    private Context appContext() {
        return Objects.requireNonNull(getContext()).getApplicationContext();
    }

    @Override
    public Uri insert(@NonNull Uri uri, ContentValues values) {
        throw new UnsupportedOperationException("Not supported");
    }

    @Override
    public int update(@NonNull Uri uri, ContentValues values, String selection,
                      String[] selectionArgs) {
        throw new UnsupportedOperationException("Not supported");
    }

    @Override
    public int delete(@NonNull Uri uri, @Nullable String selection, String[] selectionArgs) {
        throw new UnsupportedOperationException("Not supported");
    }

}
