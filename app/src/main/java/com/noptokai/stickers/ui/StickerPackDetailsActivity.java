/*
 * Copyright (c) WhatsApp Inc. and its affiliates.
 * All rights reserved.
 *
 * This source code is licensed under the BSD-style license found in the
 * LICENSE file in the root directory of this source tree.
 */

package com.noptokai.stickers.ui;

import static android.view.View.GONE;
import static android.view.View.VISIBLE;
import static com.noptokai.stickers.provider.CustomStickerContentProvider.METHOD_UPDATE_STICKER_PACK;
import static com.noptokai.stickers.ui.fragment.StickerPackCardFragment.EXTRA_CARD_FRAGMENT_TYPE;
import static com.noptokai.stickers.ui.viewmodel.StickerPackViewModel.EXTRA_STICKER_PACK;
import static com.noptokai.stickers.ui.viewmodel.StickerPackViewModel.EXTRA_STICKER_PACK_EMAIL;
import static com.noptokai.stickers.ui.viewmodel.StickerPackViewModel.EXTRA_STICKER_PACK_ID;
import static com.noptokai.stickers.ui.viewmodel.StickerPackViewModel.EXTRA_STICKER_PACK_LICENSE_AGREEMENT;
import static com.noptokai.stickers.ui.viewmodel.StickerPackViewModel.EXTRA_STICKER_PACK_PRIVACY_POLICY;
import static com.noptokai.stickers.ui.viewmodel.StickerPackViewModel.EXTRA_STICKER_PACK_TRAY_IMAGE_URI;
import static com.noptokai.stickers.ui.viewmodel.StickerPackViewModel.EXTRA_STICKER_PACK_WEBSITE;

import android.content.Intent;
import android.os.AsyncTask;
import android.os.Bundle;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.lifecycle.SavedStateHandleSupport;
import androidx.lifecycle.ViewModelProvider;
import androidx.lifecycle.viewmodel.MutableCreationExtras;

import com.noptokai.stickers.BuildConfig;
import com.noptokai.stickers.R;
import com.noptokai.stickers.ui.fragment.StickerPackCardFragment;
import com.noptokai.stickers.ui.viewmodel.StickerPackDetailsViewModel;
import com.noptokai.stickers.ui.viewmodel.uistate.StickerPackUiState;
import com.noptokai.stickers.util.WhitelistCheck;

import java.lang.ref.WeakReference;
import java.util.Objects;


public class StickerPackDetailsActivity extends AddStickerPackActivity {


    /**
     * Do not change below values of below 3 lines as this is also used by WhatsApp
     */
//    public static final String EXTRA_STICKER_PACK_ID = "sticker_pack_id";


    private MenuItem editAction;
    private MenuItem saveAction;
    private MenuItem cancelAction;
    private MenuItem infoAction;
    private View addButton;
    private View alreadyAddedText;

    private WhiteListCheckAsyncTask whiteListCheckAsyncTask;
    private StickerPackDetailsViewModel viewModel;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sticker_pack_details);

        StickerPackUiState stickerPack = getIntent().getParcelableExtra(EXTRA_STICKER_PACK);
        assert stickerPack != null;
        initViewModel(savedInstanceState);

        alreadyAddedText = findViewById(R.id.already_added_text);
        addButton = findViewById(R.id.add_to_whatsapp_button);
        addButton.setOnClickListener(v -> addStickerPackToWhatsApp(Objects.requireNonNull(stickerPack).getIdentifier(), stickerPack.getName()));
        findViewById(R.id.delete_button).setOnClickListener(this::showDeleteAlertDialog);

        initSupportActionBar(true, R.string.title_activity_sticker_pack_details);
    }

    private void initViewModel(Bundle savedInstanceState) {
        MutableCreationExtras extras = getMutableCreationExtras();
        viewModel = new ViewModelProvider(
                getViewModelStore(),
                ViewModelProvider.Factory.from(StickerPackDetailsViewModel.INITIALIZER),
                extras)
                .get(StickerPackDetailsViewModel.class);
        addStickerPackCardFragment(savedInstanceState);
    }

    @Override
    protected void onResume() {
        super.onResume();
        whiteListCheckAsyncTask = new WhiteListCheckAsyncTask(this);
        whiteListCheckAsyncTask.execute(viewModel.getStickerPack());
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (whiteListCheckAsyncTask != null && !whiteListCheckAsyncTask.isCancelled()) {
            whiteListCheckAsyncTask.cancel(true);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        viewModel.deleteTempDir();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.sticker_pack_details_toolbar, menu);
        editAction = menu.findItem(R.id.action_edit);
        saveAction = menu.findItem(R.id.action_save);
        cancelAction = menu.findItem(R.id.action_cancel);
        infoAction = menu.findItem(R.id.action_info);
        return super.onCreateOptionsMenu(menu);
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.action_info) {
            launchInfoActivity();
            return true;
        } else if (item.getItemId() == R.id.action_save) {
            saveStickerPack();
            return true;
        } else if (item.getItemId() == R.id.action_edit || item.getItemId() == R.id.action_cancel) {
            toggleEditStickerPack(item.getItemId());
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    public void toggleEditStickerPack(int actionId) {
        StickerPackCardFragment fragment = (StickerPackCardFragment) getSupportFragmentManager().findFragmentById(R.id.sticker_pack_card_fragment_container);
        assert fragment != null;
        if (actionId == R.id.action_edit) {
            fragment.enableEditing();
            subscribeToStickerPackChanges();
        } else {
            if (actionId == R.id.action_cancel) {
                fragment.discardUnsavedChanges();
                viewModel.discardUnsavedChanges();
                viewModel.deleteTempDir();
            }
            fragment.disableEditing();
            unsubscribeFromStickerPackChanges();
        }
        changeMenuItemsVisibility(actionId);
    }

    private void changeMenuItemsVisibility(int actionId) {
        if (actionId == R.id.action_edit) {
            infoAction.setVisible(false);
            editAction.setVisible(false);
            saveAction.setVisible(true);
            saveAction.setEnabled(false);
            cancelAction.setVisible(true);
        } else {
            infoAction.setVisible(true);
            editAction.setVisible(true);
            saveAction.setVisible(false);
            cancelAction.setVisible(false);
        }
    }

    @NonNull
    private MutableCreationExtras getMutableCreationExtras() {
        MutableCreationExtras extras = new MutableCreationExtras(getDefaultViewModelCreationExtras());
        extras.set(SavedStateHandleSupport.DEFAULT_ARGS_KEY, getIntent().getExtras());
        return extras;
    }

    private void addStickerPackCardFragment(Bundle savedInstanceState) {
        Bundle args = new Bundle(1);
        args.putSerializable(EXTRA_CARD_FRAGMENT_TYPE, StickerPackCardFragment.Type.DETAILS);
        if (savedInstanceState == null) {
            getSupportFragmentManager().beginTransaction()
                    .setReorderingAllowed(true)
                    .add(R.id.sticker_pack_card_fragment_container, StickerPackCardFragment.class, args)
                    .commit();
        }
    }

    private void subscribeToStickerPackChanges() {
        viewModel.stickerPackChanges().observe(this, this::handleStickerPackChange);
    }

    private void handleStickerPackChange(boolean isStickerPackDifferent) {
        Log.d(getClass().getSimpleName(), "SaveAction enabled: " + isStickerPackDifferent);
        saveAction.setEnabled(isStickerPackDifferent);
    }

    private void unsubscribeFromStickerPackChanges() {
        viewModel.stickerPackChanges().removeObservers(this);
    }

    private void saveStickerPack() {
        viewModel.updatedIds().observe(this, this::handleUpdate);
        viewModel.updateStickerPack();
        toggleEditStickerPack(R.id.action_save);
    }

    private void handleUpdate(long id) {
        assert id > 0;
        StickerPackCardFragment fragment = (StickerPackCardFragment) getSupportFragmentManager().findFragmentById(R.id.sticker_pack_card_fragment_container);
        assert fragment != null;
        fragment.getStickerPreviewAdapter().setStickerUris(viewModel.getStickerUris());
        persistImagesInContentProvider();
    }

    private void persistImagesInContentProvider() {
        Bundle bundle = new Bundle();
        bundle.putParcelable(EXTRA_STICKER_PACK, viewModel.getStickerPack());
        getApplication().getContentResolver().call(
                BuildConfig.CONTENT_PROVIDER_AUTHORITY, METHOD_UPDATE_STICKER_PACK, null, bundle);
    }

    private void deleteStickerPack() {
        viewModel.deletedIds().observe(this, this::handleDeleteOk);
        viewModel.deleteStickerPack();
    }

    private void handleDeleteOk(long id) {
        if (id != 0) {
            finish();
        }
    }

    private void launchInfoActivity() {
        StickerPackUiState stickerPack = viewModel.getStickerPack();
        Intent intent = new Intent(StickerPackDetailsActivity.this, StickerPackInfoActivity.class);
        intent.putExtra(EXTRA_STICKER_PACK_ID, stickerPack.getIdentifier());
        intent.putExtra(EXTRA_STICKER_PACK_WEBSITE, stickerPack.getPublisherWebsite());
        intent.putExtra(EXTRA_STICKER_PACK_EMAIL, stickerPack.getPublisherEmail());
        intent.putExtra(EXTRA_STICKER_PACK_PRIVACY_POLICY, stickerPack.getPrivacyPolicyWebsite());
        intent.putExtra(EXTRA_STICKER_PACK_LICENSE_AGREEMENT, stickerPack.getLicenseAgreementWebsite());
        intent.putExtra(EXTRA_STICKER_PACK_TRAY_IMAGE_URI, stickerPack.getTrayImage().getUri().toString());
        startActivity(intent);
    }

    private void showDeleteAlertDialog(final View view) {
        final StickerPackDetailsActivity activity = this;
        AlertDialog.Builder builder = new AlertDialog.Builder(activity, R.style.Theme_AppCompat_Dialog_Alert);
        builder.setTitle(R.string.dialog_delete_sticker_pack_title)
                .setMessage(R.string.dialog_delete_sticker_pack_message)
                .setPositiveButton(R.string.positive_button, (dialog, id) ->
                        activity.deleteStickerPack())
                .setNegativeButton(R.string.negative_button, (dialog, id) -> {
                });
        AlertDialog dialog = builder.create();
        dialog.show();
    }

    private void updateAddUI(Boolean isWhitelisted) {
        if (isWhitelisted) {
            addButton.setVisibility(GONE);
            alreadyAddedText.setVisibility(VISIBLE);
        } else {
            addButton.setVisibility(VISIBLE);
            alreadyAddedText.setVisibility(GONE);
        }
    }

    static class WhiteListCheckAsyncTask extends AsyncTask<StickerPackUiState, Void, Boolean> {
        private final WeakReference<StickerPackDetailsActivity> stickerPackDetailsActivityWeakReference;

        WhiteListCheckAsyncTask(StickerPackDetailsActivity stickerPackListActivity) {
            this.stickerPackDetailsActivityWeakReference = new WeakReference<>(stickerPackListActivity);
        }

        @Override
        protected final Boolean doInBackground(StickerPackUiState... stickerPacks) {
            StickerPackUiState stickerPack = stickerPacks[0];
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
