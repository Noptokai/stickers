/*
 * Copyright (c) WhatsApp Inc. and its affiliates.
 * All rights reserved.
 *
 * This source code is licensed under the BSD-style license found in the
 * LICENSE file in the root directory of this source tree.
 */

package com.noptokai.stickers.ui;

import android.content.Intent;
import android.net.Uri;
import android.os.AsyncTask;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;

import com.noptokai.stickers.R;
import com.noptokai.stickers.entity.StickerPack;
import com.noptokai.stickers.entity.StickerPackException;
import com.noptokai.stickers.ui.component.StickerPackCardFragment;
import com.noptokai.stickers.usecase.StickerPackUseCase;
import com.noptokai.stickers.util.WhitelistCheck;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;


public class StickerPackDetailsActivity extends AddStickerPackActivity {


    public static final int RESULT_STICKER_PACK_DELETED = 1;

    /**
     * Do not change below values of below 3 lines as this is also used by WhatsApp
     */
    public static final String EXTRA_STICKER_PACK_ID = "sticker_pack_id";
    public static final String EXTRA_STICKER_PACK_AUTHORITY = "sticker_pack_authority";
    public static final String EXTRA_STICKER_PACK_NAME = "sticker_pack_name";

    public static final String EXTRA_STICKER_PACK_PUBLISHER = "sticker_pack_publisher";
    public static final String EXTRA_STICKER_PACK_TRAY_IMAGE_URI = "sticker_pack_tray_image_uri";
    public static final String EXTRA_STICKER_PACK_STICKER_URIS = "sticker_pack_sticker_uris";
    public static final String EXTRA_STICKER_PACK_ANIMATION = "sticker_pack_animation";
    public static final String EXTRA_STICKER_PACK_WEBSITE = "sticker_pack_website";
    public static final String EXTRA_STICKER_PACK_EMAIL = "sticker_pack_email";
    public static final String EXTRA_STICKER_PACK_PRIVACY_POLICY = "sticker_pack_privacy_policy";
    public static final String EXTRA_STICKER_PACK_LICENSE_AGREEMENT = "sticker_pack_license_agreement";

    private View addButton;
    private View alreadyAddedText;
    private WhiteListCheckAsyncTask whiteListCheckAsyncTask;

    private StickerPackUseCase stickerPackUseCase;
    private StickerPack stickerPack;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sticker_pack_details);

        this.stickerPackUseCase = getAppContainer().useCase();
        stickerPack = getIntent().getParcelableExtra(StickerPackListActivity.EXTRA_STICKER_PACK);
        addStickerPackCardFragment(savedInstanceState);

        alreadyAddedText = findViewById(R.id.already_added_text);
        addButton = findViewById(R.id.add_to_whatsapp_button);
        addButton.setOnClickListener(v -> addStickerPackToWhatsApp(stickerPack.getIdentifier(), stickerPack.getName()));
        findViewById(R.id.delete_button).setOnClickListener(this::showDeleteAlertDialog);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle(R.string.title_activity_sticker_pack_details);
        }
    }

    @NonNull
    private Bundle buildStickerPackCardFragmentBundle() {
        Bundle bundle = new Bundle();
        bundle.putString(EXTRA_STICKER_PACK_NAME, stickerPack.getName());
        bundle.putString(EXTRA_STICKER_PACK_PUBLISHER, stickerPack.getPublisher());
        bundle.putString(EXTRA_STICKER_PACK_TRAY_IMAGE_URI, stickerPackUseCase.getImageUri(
                stickerPack.getIdentifier(), stickerPack.getTrayImageFile()).toString());
        List<String> stickerUris = stickerPack.getStickers().stream()
                .map(sticker -> stickerPackUseCase.getImageUri(stickerPack.getIdentifier(), sticker.getImageFileName()).toString())
                .collect(Collectors.toList());
        bundle.putStringArrayList(EXTRA_STICKER_PACK_STICKER_URIS, (ArrayList<String>) stickerUris);
        bundle.putBoolean(EXTRA_STICKER_PACK_ANIMATION, stickerPack.isAnimatedStickerPack());
        return bundle;
    }

    @Override
    protected void onResume() {
        super.onResume();
        whiteListCheckAsyncTask = new WhiteListCheckAsyncTask(this);
        whiteListCheckAsyncTask.execute(stickerPack);
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (whiteListCheckAsyncTask != null && !whiteListCheckAsyncTask.isCancelled()) {
            whiteListCheckAsyncTask.cancel(true);
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.sticker_pack_details_toolbar, menu);
        return super.onCreateOptionsMenu(menu);
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.action_info && stickerPack != null) {
            Uri trayImageUri = stickerPackUseCase.getImageUri(stickerPack.getIdentifier(), stickerPack.getTrayImageFile());
            launchInfoActivity(stickerPack.getPublisherWebsite(), stickerPack.getPublisherEmail(), stickerPack.getPrivacyPolicyWebsite(), stickerPack.getLicenseAgreementWebsite(), trayImageUri.toString());
            return true;
        }else if(item.getItemId() == R.id.action_edit && stickerPack != null) {
            toggleEditStickerPack(item);
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void toggleEditStickerPack(MenuItem item) {
        StickerPackCardFragment fragment = (StickerPackCardFragment) getSupportFragmentManager().findFragmentById(R.id.sticker_pack_card_fragment_container);
        assert fragment != null;
        if(fragment.isEditable()){
            fragment.disableEditing();
            item.setTitle(R.string.edit_sticker_pack_button);
        }else{
            fragment.enableEditing();
            item.setTitle(R.string.cancel_edit_sticker_pack_button);
        }
    }

    private void addStickerPackCardFragment(Bundle savedInstanceState) {
        Bundle stickerPackBundle = buildStickerPackCardFragmentBundle();
        if (savedInstanceState == null) {
            getSupportFragmentManager().beginTransaction()
                    .setReorderingAllowed(true)
                    .add(R.id.sticker_pack_card_fragment_container, StickerPackCardFragment.class, stickerPackBundle)
                    .commit();
        }
    }

    private void deleteStickerPack(View view) {
        try {
            int stickerPacksDeleted = stickerPackUseCase.deleteStickerPack(stickerPack.getIdentifier());
            if (stickerPacksDeleted == 0) {
                Toast.makeText(view.getContext(), "Sticker pack wasn't found.", Toast.LENGTH_LONG).show();
            } else if (stickerPacksDeleted == 1) {
                setResult(RESULT_STICKER_PACK_DELETED);
                finish();
            }
        } catch (StickerPackException e) {
            Toast.makeText(view.getContext(), "Could not delete sticker pack", Toast.LENGTH_LONG).show();
        }
    }

    private void launchInfoActivity(String publisherWebsite, String publisherEmail, String privacyPolicyWebsite, String licenseAgreementWebsite, String trayImageUriString) {
        Intent intent = new Intent(StickerPackDetailsActivity.this, StickerPackInfoActivity.class);
        intent.putExtra(EXTRA_STICKER_PACK_ID, stickerPack.getIdentifier());
        intent.putExtra(EXTRA_STICKER_PACK_WEBSITE, publisherWebsite);
        intent.putExtra(EXTRA_STICKER_PACK_EMAIL, publisherEmail);
        intent.putExtra(EXTRA_STICKER_PACK_PRIVACY_POLICY, privacyPolicyWebsite);
        intent.putExtra(EXTRA_STICKER_PACK_LICENSE_AGREEMENT, licenseAgreementWebsite);
        intent.putExtra(EXTRA_STICKER_PACK_TRAY_IMAGE_URI, trayImageUriString);
        startActivity(intent);
    }

    private void showDeleteAlertDialog(final View view) {
        final StickerPackDetailsActivity activity = this;
        AlertDialog.Builder builder = new AlertDialog.Builder(activity, R.style.Theme_AppCompat_Dialog_Alert);
        builder
                .setTitle(R.string.dialog_delete_sticker_pack_title)
                .setMessage(R.string.dialog_delete_sticker_pack_message)
                .setPositiveButton(R.string.positive_button, (dialog, id) ->
                        activity.deleteStickerPack(view))
                .setNegativeButton(R.string.negative_button, (dialog, id) -> {
                });
        AlertDialog dialog = builder.create();
        dialog.show();
    }

    private void updateAddUI(Boolean isWhitelisted) {
        if (isWhitelisted) {
            addButton.setVisibility(View.GONE);
            alreadyAddedText.setVisibility(View.VISIBLE);
        } else {
            addButton.setVisibility(View.VISIBLE);
            alreadyAddedText.setVisibility(View.GONE);
        }
    }

    static class WhiteListCheckAsyncTask extends AsyncTask<StickerPack, Void, Boolean> {
        private final WeakReference<StickerPackDetailsActivity> stickerPackDetailsActivityWeakReference;

        WhiteListCheckAsyncTask(StickerPackDetailsActivity stickerPackListActivity) {
            this.stickerPackDetailsActivityWeakReference = new WeakReference<>(stickerPackListActivity);
        }

        @Override
        protected final Boolean doInBackground(StickerPack... stickerPacks) {
            StickerPack stickerPack = stickerPacks[0];
            final StickerPackDetailsActivity stickerPackDetailsActivity = stickerPackDetailsActivityWeakReference.get();
            if (stickerPackDetailsActivity == null) {
                return false;
            }
            return WhitelistCheck.isWhitelisted(stickerPackDetailsActivity, stickerPack.getIdentifier());
        }

        @Override
        protected void onPostExecute(Boolean isWhitelisted) {
            final StickerPackDetailsActivity stickerPackDetailsActivity = stickerPackDetailsActivityWeakReference.get();
            if (stickerPackDetailsActivity != null) {
                stickerPackDetailsActivity.updateAddUI(isWhitelisted);
            }
        }
    }
}
