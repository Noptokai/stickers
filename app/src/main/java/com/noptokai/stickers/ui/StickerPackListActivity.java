/*
 * Copyright (c) WhatsApp Inc. and its affiliates.
 * All rights reserved.
 *
 * This source code is licensed under the BSD-style license found in the
 * LICENSE file in the root directory of this source tree.
 */

package com.noptokai.stickers.ui;

import static com.noptokai.stickers.provider.CustomStickerContentProvider.METHOD_INIT_OR_UPDATE;
import static com.noptokai.stickers.ui.CreateStickerPackActivity.RESULT_ERROR;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResult;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.DividerItemDecoration;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.noptokai.stickers.BuildConfig;
import com.noptokai.stickers.R;
import com.noptokai.stickers.domain.StickerPackOperation;
import com.noptokai.stickers.ui.recyclerview.StickerPackListAdapter;
import com.noptokai.stickers.ui.recyclerview.StickerPackListItemViewHolder;
import com.noptokai.stickers.ui.viewmodel.StickerPackListViewModel;
import com.noptokai.stickers.ui.viewmodel.uistate.StickerPackUiState;

import java.util.ArrayList;
import java.util.List;


public class StickerPackListActivity extends AddStickerPackActivity {


    public static final String EXTRA_STICKER_PACK_LIST = "sticker_pack_list";
    public static final String EXTRA_STICKER_PACK = "sticker_pack";
    private static final int STICKER_PREVIEW_DISPLAY_LIMIT = 5;

    private LinearLayoutManager packLayoutManager;
    private RecyclerView packRecyclerView;
    private StickerPackListAdapter stickerPacksAdapter;
//    private WhiteListCheckAsyncTask whiteListCheckAsyncTask;

    private final ActivityResultLauncher<Intent> createStickerPack =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), this::createStickerPackCallback);

    private final StickerPackListAdapter.OnAddButtonClickedListener onAddButtonClickedListener = pack ->
            addStickerPackToWhatsApp(pack.getIdentifier(), pack.getName());

    private View progressBar;
    private StickerPackListViewModel viewModel;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sticker_pack_list);
        overridePendingTransition(0, 0);

        progressBar = findViewById(R.id.entry_activity_progress);
        findViewById(R.id.new_sticker_pack_fab).setOnClickListener(this::createStickerPack);

        initViewModel();
        initSupportActionBar(false, R.string.title_activity_sticker_packs_list);
    }

    @Override
    protected void onResume() {
        super.onResume();
//        whiteListCheckAsyncTask = new WhiteListCheckAsyncTask(this);
//        whiteListCheckAsyncTask.execute(stickerPacks.toArray(new StickerPackUiState[0]));
    }

    @Override
    protected void onPause() {
        super.onPause();
//        if (whiteListCheckAsyncTask != null && !whiteListCheckAsyncTask.isCancelled()) {
//            whiteListCheckAsyncTask.cancel(true);
//        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
    }

    private void initViewModel() {
        if (viewModel == null) {
            viewModel = new ViewModelProvider(this, ViewModelProvider.Factory.from(StickerPackListViewModel.INITIALIZER))
                    .get(StickerPackListViewModel.class);
            viewModel.getStickerPacks().observe(this, this::showPacksOrError);
            viewModel.getStickerPacks().observe(this, this::updateProvider);
        }
    }

    private void showPacksOrError(List<StickerPackUiState> stickerPacks) {
        progressBar.setVisibility(View.GONE);
        if (isStickerPackError(stickerPacks)) {
            showErrorMessage(stickerPacks.get(1).getError());
        } else {
            showStickerPacks(stickerPacks);
        }
    }

    private boolean isStickerPackError(@NonNull List<StickerPackUiState> stickerPacks) {
        return stickerPacks.size() == 1 && stickerPacks.get(0).getError() != null;
    }

    private void showErrorMessage(Throwable e) {
        Log.e(getClass().getSimpleName(), "Could not load sticker packs", e);
        progressBar.setVisibility(View.GONE);
        final TextView errorMessageTV = findViewById(R.id.error_message);
        errorMessageTV.setText(getString(R.string.error_message, "Could not load sticker packs"));
    }

    private void updateProvider(List<StickerPackUiState> stickerPacks) {
        Bundle bundle = new Bundle();
        bundle.putParcelableArrayList(EXTRA_STICKER_PACK_LIST, (ArrayList<StickerPackUiState>) stickerPacks);
        getApplicationContext().getContentResolver().call(
                BuildConfig.CONTENT_PROVIDER_AUTHORITY, METHOD_INIT_OR_UPDATE, null, bundle);
    }

    private void showStickerPacks(List<StickerPackUiState> stickerPacks) {
        if (stickerPacksAdapter == null) {
            initRecyclerView(stickerPacks);
        } else {
            updateAdapterStickerPacks(stickerPacks);
        }
    }

    private void updateAdapterStickerPacks(List<StickerPackUiState> stickerPacks) {
        List<StickerPackUiState> adapterStickerPacks = stickerPacksAdapter.getStickerPacks();
        int listSizeDiff = stickerPacks.size() - adapterStickerPacks.size();
        StickerPackOperation operation = StickerPackOperation.fromCode(listSizeDiff);
        stickerPacksAdapter.setStickerPackList(stickerPacks);
        switch (operation) {
            case REMOVE:
                notifyAdapterItemRemoved(stickerPacks, adapterStickerPacks, operation);
                break;
            case CHANGE:
                notifyAdapterItemChangedOrFirstFetch(stickerPacks, adapterStickerPacks, operation);
                break;
            case ADD:
                notifyAdapterItemAdded(stickerPacks, operation);
                break;
            default:
                throw new IllegalStateException("Invalid sticker pack operation");
        }
    }

    private void notifyAdapterItemAdded(List<StickerPackUiState> stickerPacks, StickerPackOperation operation) {
        notifyAdapterItemOrDataSetChange(stickerPacks.size() - 1, operation);
    }

    private void notifyAdapterItemChangedOrFirstFetch(List<StickerPackUiState> stickerPacks, List<StickerPackUiState> adapterStickerPacks, StickerPackOperation operation) {
        if (!stickerPacks.isEmpty()) {
            int updatedStickerPackIndex = -1;
            for (int i = 0; i < stickerPacks.size() && updatedStickerPackIndex == -1; i++) {
                if (!stickerPacks.get(i).equals(adapterStickerPacks.get(i))) {
                    updatedStickerPackIndex = i;
                }
            }
            notifyAdapterItemOrDataSetChange(updatedStickerPackIndex, operation);
        }
    }

    private void notifyAdapterItemRemoved(List<StickerPackUiState> stickerPacks, List<StickerPackUiState> adapterStickerPacks, StickerPackOperation operation) {
        int deletedStickerPackIndex = -1;
        for (int i = 0; i < stickerPacks.size() && deletedStickerPackIndex == -1; i++) {
            if (!stickerPacks.get(i).getIdentifier().equals(adapterStickerPacks.get(i).getIdentifier())) {
                deletedStickerPackIndex = i;
            }
        }
        notifyAdapterItemOrDataSetChange(deletedStickerPackIndex, operation);
    }

    private void notifyAdapterItemOrDataSetChange(int position, StickerPackOperation operation) {
        if (position == -1) {
            stickerPacksAdapter.notifyDataSetChanged();
        } else if (operation == StickerPackOperation.REMOVE) {
            stickerPacksAdapter.notifyItemRemoved(position);
        } else if (operation == StickerPackOperation.CHANGE) {
            stickerPacksAdapter.notifyItemChanged(position);
        } else if (operation == StickerPackOperation.ADD) {
            stickerPacksAdapter.notifyItemInserted(position);
        }
    }

    private void initRecyclerView(List<StickerPackUiState> stickerPacks) {
        packRecyclerView = findViewById(R.id.sticker_pack_list);
        stickerPacksAdapter = new StickerPackListAdapter(stickerPacks, onAddButtonClickedListener);
        packRecyclerView.setAdapter(stickerPacksAdapter);
        packLayoutManager = new LinearLayoutManager(getApplicationContext());
        packLayoutManager.setOrientation(RecyclerView.VERTICAL);
        DividerItemDecoration dividerItemDecoration = new DividerItemDecoration(
                packRecyclerView.getContext(),
                packLayoutManager.getOrientation()
        );
        packRecyclerView.addItemDecoration(dividerItemDecoration);
        packRecyclerView.setLayoutManager(packLayoutManager);
        packRecyclerView.getViewTreeObserver().addOnGlobalLayoutListener(this::recalculateColumnCount);
    }

    private void createStickerPack(View view) {
        Intent intent = new Intent(this, CreateStickerPackActivity.class);
        createStickerPack.launch(intent);
    }

    private void createStickerPackCallback(ActivityResult result) {
        if (result.getResultCode() == RESULT_ERROR) {
            Toast.makeText(this, "Could not create sticker pack", Toast.LENGTH_LONG).show();
        }
    }

    private void recalculateColumnCount() {
        final int previewSize = getResources().getDimensionPixelSize(R.dimen.sticker_pack_list_item_preview_image_size);
        int firstVisibleItemPosition = packLayoutManager.findFirstVisibleItemPosition();
        StickerPackListItemViewHolder viewHolder = (StickerPackListItemViewHolder) packRecyclerView.findViewHolderForAdapterPosition(firstVisibleItemPosition);
        if (viewHolder != null) {
            final int widthOfImageRow = viewHolder.imageRowView.getMeasuredWidth();
            final int max = Math.max(widthOfImageRow / previewSize, 1);
            int maxNumberOfImagesInARow = Math.min(STICKER_PREVIEW_DISPLAY_LIMIT, max);
            int minMarginBetweenImages = (widthOfImageRow - maxNumberOfImagesInARow * previewSize) / (maxNumberOfImagesInARow - 1);
            stickerPacksAdapter.setImageRowSpec(maxNumberOfImagesInARow, minMarginBetweenImages);
        }
    }


//    private static class WhiteListCheckAsyncTask extends AsyncTask<StickerPackUiState, Void, List<StickerPackUiState>> {
//
//
//        private final WeakReference<StickerPackListActivity> stickerPackListActivityWeakReference;
//
//
//        WhiteListCheckAsyncTask(StickerPackListActivity stickerPackListActivity) {
//            this.stickerPackListActivityWeakReference = new WeakReference<>(stickerPackListActivity);
//        }
//
//        @Override
//        protected final List<StickerPackUiState> doInBackground(StickerPackUiState... stickerPackArray) {
//            final StickerPackListActivity stickerPackListActivity = stickerPackListActivityWeakReference.get();
//            if (stickerPackListActivity == null) {
//                return Arrays.asList(stickerPackArray);
//            }
//            for (StickerPackUiState stickerPack : stickerPackArray) {
//                stickerPack.setWhitelisted(WhitelistCheck.isWhitelisted(stickerPackListActivity, stickerPack.getIdentifier()));
//            }
//            return Arrays.asList(stickerPackArray);
//        }
//
//        @Override
//        protected void onPostExecute(List<StickerPackUiState> stickerPackList) {
//            final StickerPackListActivity stickerPackListActivity = stickerPackListActivityWeakReference.get();
//            if (stickerPackListActivity != null) {
//                stickerPackListActivity.allStickerPacksListAdapter.setStickerPackList(stickerPackList);
//                stickerPackListActivity.allStickerPacksListAdapter.notifyDataSetChanged();
//            }
//        }
//    }

}
