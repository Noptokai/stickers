/*
 * Copyright (c) WhatsApp Inc. and its affiliates.
 * All rights reserved.
 *
 * This source code is licensed under the BSD-style license found in the
 * LICENSE file in the root directory of this source tree.
 */

package com.noptokai.stickers.ui;

import static com.noptokai.stickers.ui.fragment.StickerPackCardFragment.EXTRA_CARD_FRAGMENT_TYPE;

import android.os.Bundle;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;

import androidx.lifecycle.ViewModelProvider;

import com.noptokai.stickers.R;
import com.noptokai.stickers.ui.fragment.StickerPackCardFragment;
import com.noptokai.stickers.ui.viewmodel.NewStickerPackViewModel;


public class CreateStickerPackActivity extends BaseActivity {


    public static final int RESULT_ERROR = 1;

    private NewStickerPackViewModel viewModel;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_create_sticker_pack);

        viewModel = new ViewModelProvider(this, ViewModelProvider.Factory.from(NewStickerPackViewModel.INITIALIZER))
                .get(NewStickerPackViewModel.class);

        addStickerPackCardFragment(savedInstanceState);
        findViewById(R.id.save_sticker_pack_button).setOnClickListener(this::saveStickerPack);

        initSupportActionBar(true, R.string.title_activity_create_sticker_pack);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        viewModel.deleteTempDir();
    }

    private void addStickerPackCardFragment(Bundle savedInstanceState) {
        Bundle args = new Bundle(1);
        args.putSerializable(EXTRA_CARD_FRAGMENT_TYPE, StickerPackCardFragment.Type.CREATE);
        if (savedInstanceState == null) {
            getSupportFragmentManager().beginTransaction()
                    .setReorderingAllowed(true)
                    .add(R.id.sticker_pack_card_fragment_container, StickerPackCardFragment.class, args)
                    .commit();
        }
    }

    private void saveStickerPack(View v) {
        setStickerPackData();
        viewModel.insertedIds().observe(this, this::setResultCode);
        viewModel.createStickerPack();
    }

    private void setResultCode(long id) {
        setResult(id == 0 ? RESULT_ERROR : RESULT_OK);
        finish();
    }

    private void setStickerPackData() {
        StickerPackCardFragment fragment = (StickerPackCardFragment) getSupportFragmentManager().findFragmentById(R.id.sticker_pack_card_fragment_container);
        assert fragment != null;
        View fragmentView = fragment.requireView();

        String packName = ((EditText) fragmentView.findViewById(R.id.pack_name)).getText().toString();
        String publisher = ((EditText) fragmentView.findViewById(R.id.author)).getText().toString();
        boolean animated = ((CheckBox) fragmentView.findViewById(R.id.animation)).isChecked();

        viewModel.setData(
                packName,
                publisher,
                animated);
    }

}
