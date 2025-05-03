/*
 * Copyright (c) WhatsApp Inc. and its affiliates.
 * All rights reserved.
 *
 * This source code is licensed under the BSD-style license found in the
 * LICENSE file in the root directory of this source tree.
 */

package com.noptokai.stickers.ui;

import static android.widget.Toast.LENGTH_LONG;

import android.content.Intent;
import android.os.AsyncTask;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Toast;

import androidx.activity.result.ActivityResult;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.recyclerview.widget.DividerItemDecoration;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.noptokai.stickers.R;
import com.noptokai.stickers.entity.StickerPack;
import com.noptokai.stickers.entity.StickerPackException;
import com.noptokai.stickers.ui.components.StickerPackListAdapter;
import com.noptokai.stickers.ui.components.StickerPackListItemViewHolder;
import com.noptokai.stickers.usecase.StickerPackUseCase;
import com.noptokai.stickers.util.WhitelistCheck;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;


public class StickerPackListActivity extends AddStickerPackActivity {


    public static final String EXTRA_STICKER_PACK_LIST_DATA = "sticker_pack_list";
    public static final String EXTRA_NEW_STICKER_PACK_DATA = "new_sticker_pack";
    private static final int STICKER_PREVIEW_DISPLAY_LIMIT = 5;

    private LinearLayoutManager packLayoutManager;
    private RecyclerView packRecyclerView;
    private StickerPackListAdapter allStickerPacksListAdapter;

    private ArrayList<StickerPack> stickerPackList;
    private WhiteListCheckAsyncTask whiteListCheckAsyncTask;

    private final ActivityResultLauncher<Intent> createStickerPack =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), this::createStickerPackCallback);

    private final ActivityResultLauncher<Intent> stickerPackDetails =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), this::stickerPackDetailsCallback);

    private StickerPackUseCase stickerPackUseCase;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sticker_pack_list);

        stickerPackUseCase = getAppContainer().useCase();

        stickerPackList = getIntent().getParcelableArrayListExtra(EXTRA_STICKER_PACK_LIST_DATA);
        stickerPackList.forEach(stickerPack ->
                Log.d(StickerPackListActivity.class.getSimpleName(), String.format("Loaded sticker pack with identifier %s", stickerPack.getIdentifier())));
        showStickerPackList();

        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(getResources().getQuantityString(R.plurals.title_activity_sticker_packs_list, stickerPackList.size()));
        }

        FloatingActionButton fab = findViewById(R.id.fab);
        fab.setOnClickListener(this::createStickerPack);
    }

    @Override
    protected void onResume() {
        super.onResume();
        whiteListCheckAsyncTask = new WhiteListCheckAsyncTask(this);
        whiteListCheckAsyncTask.execute(stickerPackList.toArray(new StickerPack[0]));
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (whiteListCheckAsyncTask != null && !whiteListCheckAsyncTask.isCancelled()) {
            whiteListCheckAsyncTask.cancel(true);
        }
    }

    private void stickerPackDetailsCallback(ActivityResult result){
        if(result.getResultCode() == StickerPackDetailsActivity.RESULT_STICKER_PACK_DELETED){
            reloadStickerPacks();
        }
    }

    private void createStickerPackCallback(ActivityResult result){
        if(result.getResultCode() == RESULT_OK){
            reloadStickerPacks();
        }
    }

    private void createStickerPack(View view){
        Intent intent = new Intent(this, CreateStickerPackActivity.class);
        createStickerPack.launch(intent);
    }

    private final StickerPackListAdapter.OnAddButtonClickedListener onAddButtonClickedListener = pack ->
            addStickerPackToWhatsApp(pack.getIdentifier(), pack.getName());

    private void recalculateColumnCount() {
        final int previewSize = getResources().getDimensionPixelSize(R.dimen.sticker_pack_list_item_preview_image_size);
        int firstVisibleItemPosition = packLayoutManager.findFirstVisibleItemPosition();
        StickerPackListItemViewHolder viewHolder = (StickerPackListItemViewHolder) packRecyclerView.findViewHolderForAdapterPosition(firstVisibleItemPosition);
        if (viewHolder != null) {
            final int widthOfImageRow = viewHolder.imageRowView.getMeasuredWidth();
            final int max = Math.max(widthOfImageRow / previewSize, 1);
            int maxNumberOfImagesInARow = Math.min(STICKER_PREVIEW_DISPLAY_LIMIT, max);
            int minMarginBetweenImages = (widthOfImageRow - maxNumberOfImagesInARow * previewSize) / (maxNumberOfImagesInARow - 1);
            allStickerPacksListAdapter.setImageRowSpec(maxNumberOfImagesInARow, minMarginBetweenImages);
        }
    }

    private void showStickerPackList() {
        packRecyclerView = findViewById(R.id.sticker_pack_list);
        allStickerPacksListAdapter = new StickerPackListAdapter(stickerPackList, onAddButtonClickedListener, stickerPackDetails);
        packRecyclerView.setAdapter(allStickerPacksListAdapter);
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

    private void reloadStickerPacks(){
        try {
            stickerPackList = (ArrayList<StickerPack>) stickerPackUseCase.getAll();
        } catch (StickerPackException e) {
            stickerPackList = new ArrayList<>();
            Toast.makeText(this, "Couldn't load sticker packs", LENGTH_LONG).show();
        }finally {
            allStickerPacksListAdapter.setStickerPackList(stickerPackList);
            allStickerPacksListAdapter.notifyDataSetChanged();
        }
    }


    private static class WhiteListCheckAsyncTask extends AsyncTask<StickerPack, Void, List<StickerPack>> {


        private final WeakReference<StickerPackListActivity> stickerPackListActivityWeakReference;


        WhiteListCheckAsyncTask(StickerPackListActivity stickerPackListActivity) {
            this.stickerPackListActivityWeakReference = new WeakReference<>(stickerPackListActivity);
        }

        @Override
        protected final List<StickerPack> doInBackground(StickerPack... stickerPackArray) {
            final StickerPackListActivity stickerPackListActivity = stickerPackListActivityWeakReference.get();
            if (stickerPackListActivity == null) {
                return Arrays.asList(stickerPackArray);
            }
            for (StickerPack stickerPack : stickerPackArray) {
                stickerPack.setWhitelisted(WhitelistCheck.isWhitelisted(stickerPackListActivity, stickerPack.getIdentifier()));
            }
            return Arrays.asList(stickerPackArray);
        }

        @Override
        protected void onPostExecute(List<StickerPack> stickerPackList) {
            final StickerPackListActivity stickerPackListActivity = stickerPackListActivityWeakReference.get();
            if (stickerPackListActivity != null) {
                stickerPackListActivity.allStickerPacksListAdapter.setStickerPackList(stickerPackList);
                stickerPackListActivity.allStickerPacksListAdapter.notifyDataSetChanged();
            }
        }
    }

}
