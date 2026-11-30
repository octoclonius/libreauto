package android.app;

import android.os.Parcel;
import android.os.Parcelable;

public class ActivityTaskManager {
    ActivityTaskManager() {
        throw new RuntimeException("Stub!");
    }

    public static class RootTaskInfo extends TaskInfo implements Parcelable {
        public static final Parcelable.Creator<RootTaskInfo> CREATOR = null;

        public RootTaskInfo() {
            throw new RuntimeException("Stub!");
        }

        @Override
        public int describeContents() {
            throw new RuntimeException("Stub!");
        }

        @Override
        public void writeToParcel(Parcel dest, int flags) {
            throw new RuntimeException("Stub!");
        }
    }
}
