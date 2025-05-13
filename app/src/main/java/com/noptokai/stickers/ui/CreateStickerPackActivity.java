/*
 * Copyright (c) WhatsApp Inc. and its affiliates.
 * All rights reserved.
 *
 * This source code is licensed under the BSD-style license found in the
 * LICENSE file in the root directory of this source tree.
 */

package com.noptokai.stickers.ui;

import static com.noptokai.stickers.ui.component.StickerPackCardFragment.DEFAULT_TRAY_IMAGE_URI;
import static com.noptokai.stickers.util.Constants.DEFAULT_TRAY_IMAGE_FILENAME;

import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;

import androidx.lifecycle.ViewModelProvider;

import com.noptokai.stickers.R;
import com.noptokai.stickers.ui.viewmodel.uistate.StickerUiState;
import com.noptokai.stickers.ui.viewmodel.uistate.TrayImageUiState;
import com.noptokai.stickers.provider.FileNameProvider;
import com.noptokai.stickers.ui.component.StickerPackCardFragment;
import com.noptokai.stickers.ui.viewmodel.NewStickerPackViewModel;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.stream.Collectors;


public class CreateStickerPackActivity extends BaseActivity {


    public static final int RESULT_ERROR = 1;

    private FileNameProvider fileNameProvider;
    private NewStickerPackViewModel viewModel;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_create_sticker_pack);

        fileNameProvider = getAppContainer().fileNameProvider();
        viewModel = new ViewModelProvider(this, ViewModelProvider.Factory.from(NewStickerPackViewModel.INITIALIZER))
                .get(NewStickerPackViewModel.class);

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
        setStickerPackData();
        viewModel.insertedIds().observe(this, this::setResultCode);
        viewModel.createStickerPack();
    }

    private void setResultCode(long id){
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
                getTrayImage(fragment.getTrayImageUri()),
                getStickers(fragment.getStickerUriList()),
                animated);
    }

    private boolean isDefaultTrayImage(Uri uri){
        return uri == DEFAULT_TRAY_IMAGE_URI;
    }

    private TrayImageUiState getTrayImage(Uri uri){
        boolean isDefaultTrayImage = isDefaultTrayImage(uri);
        String fileName;
        byte[] content;
        if(isDefaultTrayImage){
            fileName = DEFAULT_TRAY_IMAGE_FILENAME;
            content = getDefaultTrayImageBytes();
        }else{
            fileName = fileNameProvider.getFileName(getBaseContext(), uri);
            content = getExternalImageBytes(uri);
        }
        return new TrayImageUiState(fileName, uri, isDefaultTrayImage, content);
    }

    private List<StickerUiState> getStickers(List<Uri> uris){
        return uris.stream().map(this::getStickerUiState).collect(Collectors.toList());
    }

    private StickerUiState getStickerUiState(Uri uri){
        String fileName = fileNameProvider.getFileName(getBaseContext(), uri);
        return new StickerUiState(0, fileName, uri, getExternalImageBytes(uri));
    }

    private byte[] getDefaultTrayImageBytes() {
        try (final InputStream inputStream = getResources().openRawResource(R.raw.default_tray_image);
             final ByteArrayOutputStream buffer = new ByteArrayOutputStream()) {
            return readBytes(inputStream, buffer);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private byte[] getExternalImageBytes(Uri uri) {
        try (final InputStream inputStream = getBaseContext().getContentResolver().openInputStream(uri);
             final ByteArrayOutputStream buffer = new ByteArrayOutputStream()) {
            assert inputStream != null;
            return readBytes(inputStream, buffer);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private byte[] readBytes(InputStream in, ByteArrayOutputStream out) throws IOException {
        int read;
        byte[] data = new byte[16384];
        while ((read = in.read(data, 0, data.length)) != -1) {
            out.write(data, 0, read);
        }
        return out.toByteArray();
    }

}
