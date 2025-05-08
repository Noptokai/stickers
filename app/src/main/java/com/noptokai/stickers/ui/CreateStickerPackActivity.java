/*
 * Copyright (c) WhatsApp Inc. and its affiliates.
 * All rights reserved.
 *
 * This source code is licensed under the BSD-style license found in the
 * LICENSE file in the root directory of this source tree.
 */

package com.noptokai.stickers.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.Toast;

import com.noptokai.stickers.R;
import com.noptokai.stickers.entity.NewStickerPack;
import com.noptokai.stickers.entity.StickerPack;
import com.noptokai.stickers.entity.StickerPackException;
import com.noptokai.stickers.ui.component.StickerPackCardFragment;
import com.noptokai.stickers.usecase.StickerPackUseCase;


public class CreateStickerPackActivity extends BaseActivity {


    private StickerPackUseCase stickerPackUseCase;
    private final NewStickerPack newStickerPack = new NewStickerPack();


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_create_sticker_pack);

        stickerPackUseCase = getAppContainer().useCase();

        addStickerPackCardFragment(savedInstanceState);
        findViewById(R.id.save_sticker_pack_button).setOnClickListener(this::saveStickerPack);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle(R.string.title_activity_create_sticker_pack);
        }
    }

    private void addStickerPackCardFragment(Bundle savedInstanceState) {
        if (savedInstanceState == null) {
            getSupportFragmentManager().beginTransaction()
                    .setReorderingAllowed(true)
                    .add(R.id.sticker_pack_card_fragment_container, StickerPackCardFragment.class, null)
                    .commit();
        }
    }

    private void saveStickerPack(View v) {
        fillNewStickerPackFields();
        StickerPack insertedStickerPack = null;
        try {
            insertedStickerPack = stickerPackUseCase.createStickerPack(getApplicationContext(), newStickerPack);
        } catch (StickerPackException e) {
            Toast.makeText(this, "Could not create sticker pack", Toast.LENGTH_LONG).show();
        } finally {
            finishActivity(insertedStickerPack);
        }
    }

    private void fillNewStickerPackFields() {
        StickerPackCardFragment fragment = (StickerPackCardFragment) getSupportFragmentManager().findFragmentById(R.id.sticker_pack_card_fragment_container);
        assert fragment != null;
        View fragmentView = fragment.requireView();

        String packName = ((EditText) fragmentView.findViewById(R.id.pack_name)).getText().toString();
        String publisher = ((EditText) fragmentView.findViewById(R.id.author)).getText().toString();
        boolean animated = ((CheckBox) fragmentView.findViewById(R.id.animation)).isChecked();

        newStickerPack.setName(packName);
        newStickerPack.setPublisher(publisher);
        newStickerPack.setAnimatedStickerPack(animated);
        newStickerPack.setTrayIconImageUri(fragment.getTrayImageUri());
        newStickerPack.addStickers(fragment.getStickerUriList());
    }

    private void finishActivity(StickerPack insertedStickerPack) {
        if (insertedStickerPack != null) {
            setResult(RESULT_OK);
        } else {
            setResult(RESULT_CANCELED);
        }
        finish();
    }
}
