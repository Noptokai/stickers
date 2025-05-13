package com.noptokai.stickers.ui.viewmodel.uistate;

import android.net.Uri;
import android.os.Parcel;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import lombok.Data;
import lombok.EqualsAndHashCode;


@Data
@EqualsAndHashCode(callSuper = true)
public class TrayImageUiState extends ImageUiState {

    public static final Creator<TrayImageUiState> CREATOR = new Creator<>() {
        @Override
        public TrayImageUiState createFromParcel(@NonNull Parcel in) {
            return new TrayImageUiState(in);
        }

        @Override
        public TrayImageUiState[] newArray(int size) {
            return new TrayImageUiState[size];
        }
    };


    private boolean isDefault;


    public TrayImageUiState() {
        super();
    }

    public TrayImageUiState(
            @NonNull String fileName,
            @Nullable Uri imageUri,
            boolean isDefault) {
        super(fileName, imageUri, null);
        this.isDefault = isDefault;
    }

    public TrayImageUiState(
            @NonNull String fileName,
            @Nullable Uri uri,
            boolean isDefault,
            byte[] content) {
        super(fileName, uri, content);
        this.isDefault = isDefault;
    }

    public TrayImageUiState(Parcel in) {
        super(in.readString(), in.readTypedObject(Uri.CREATOR));
        isDefault = in.readByte() != 0;
    }

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(@NonNull Parcel dest, int flags) {
        dest.writeString(getFileName());
        dest.writeTypedObject(getUri(), flags);
        dest.writeByte((byte) (isDefault ? 1 : 0));
    }

}
