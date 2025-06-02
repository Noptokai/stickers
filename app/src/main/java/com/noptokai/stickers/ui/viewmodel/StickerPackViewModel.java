package com.noptokai.stickers.ui.viewmodel;

import static com.noptokai.stickers.ui.fragment.StickerPackCardFragment.DEFAULT_TRAY_IMAGE_URI;
import static com.noptokai.stickers.util.Constants.DEFAULT_TRAY_IMAGE_FILENAME;

import android.net.Uri;

import androidx.lifecycle.viewmodel.CreationExtras;

import com.noptokai.stickers.R;
import com.noptokai.stickers.ui.viewmodel.uistate.StickerPackUiState;
import com.noptokai.stickers.ui.viewmodel.uistate.StickerUiState;
import com.noptokai.stickers.ui.viewmodel.uistate.TrayImageUiState;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.stream.Collectors;

import lombok.Getter;
import lombok.NonNull;

@Getter
public abstract class StickerPackViewModel extends BaseViewModel {


    private final StickerPackUiState stickerPack;


    StickerPackViewModel(CreationExtras creationExtras, @NonNull StickerPackUiState stickerPack) {
        super(creationExtras);
        this.stickerPack = stickerPack;
    }

    private static boolean isDefaultTrayImage(Uri uri) {
        return DEFAULT_TRAY_IMAGE_URI.equals(uri);
    }

    public abstract void setName(String name);

    public abstract void setPublisher(String publisher);

    public abstract void setTrayImage(Uri uri);

    public abstract List<StickerUiState> getStickers();

    public abstract void addStickers(List<Uri> uris);

    public abstract void removeStickers(List<StickerUiState> stickers);

    public abstract void setIsAnimated(boolean isAnimated);

    public abstract boolean hasStickerPackChanged();

    TrayImageUiState toTrayImage(Uri uri) {
        return new TrayImageUiState(
                getTrayImageFileName(uri),
                uri,
                isDefaultTrayImage(uri),
                getTrayImageBytes(uri)
        );
    }

    List<StickerUiState> toStickers(List<Uri> uris) {
        return uris.stream().map(this::toSticker).collect(Collectors.toList());
    }

    byte[] getExternalImageBytes(Uri uri) {
        try (final InputStream inputStream = getApplication().getContentResolver().openInputStream(uri);
             final ByteArrayOutputStream buffer = new ByteArrayOutputStream()) {
            assert inputStream != null;
            return readBytes(inputStream, buffer);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private StickerUiState toSticker(Uri uri) {
        return new StickerUiState(
                0,
                getFileName(uri),
                uri,
                getExternalImageBytes(uri)
        );
    }

    private String getTrayImageFileName(Uri uri) {
        String fileName = DEFAULT_TRAY_IMAGE_FILENAME;
        if (!StickerPackViewModel.isDefaultTrayImage(uri)) {
            fileName = getFileName(uri);
        }
        return fileName;
    }

    private String getFileName(Uri uri) {
        return fileNameProvider().getFileName(getApplication().getApplicationContext(), uri);
    }

    private byte[] getTrayImageBytes(Uri uri) {
        return isDefaultTrayImage(uri) ? getDefaultTrayImageBytes() : getExternalImageBytes(uri);
    }

    private byte[] getDefaultTrayImageBytes() {
        try (final InputStream inputStream = getApplication().getResources().openRawResource(R.raw.default_tray_image);
             final ByteArrayOutputStream buffer = new ByteArrayOutputStream()) {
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
