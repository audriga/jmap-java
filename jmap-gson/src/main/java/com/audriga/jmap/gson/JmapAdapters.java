/*
 * Copyright 2019 Daniel Gultsch
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 */

package com.audriga.jmap.gson;

import com.audriga.jmap.gson.adapter.*;
import com.audriga.jmap.gson.deserializer.*;
import com.audriga.jmap.gson.factory.AtTypeSealedAdapterFactory;
import com.audriga.jmap.gson.factory.InlineRecordAdapterFactory;
import com.audriga.jmap.gson.factory.MethodCallArgAdapterFactory;
import com.audriga.jmap.gson.factory.OmitEmptyAdapterFactory;
import com.audriga.jmap.gson.factory.RecordAdapterFactory;
import com.audriga.jmap.gson.factory.SetAsObjectAdapterFactory;
import com.audriga.jmap.gson.factory.SingletonSetMethodCallAdapterFactory;
import com.audriga.jmap.gson.factory.TypeInjectionAdapterFactory;
import com.audriga.jmap.gson.factory.VendorPropertyMapAdapterFactory;
import com.audriga.jmap.gson.serializer.*;
import com.google.gson.GsonBuilder;

public final class JmapAdapters {

    private JmapAdapters() {}

    public static void register(GsonBuilder builder) {
        // Without this, LocalDateTime map keys like recurrenceOverrides lose their seconds.
        builder.enableComplexMapKeySerialization();

        builder.registerTypeAdapterFactory(new RecordAdapterFactory())
                .registerTypeAdapterFactory(new InlineRecordAdapterFactory())
                .registerTypeAdapterFactory(new TypeInjectionAdapterFactory())
                .registerTypeAdapterFactory(new AtTypeSealedAdapterFactory())
                .registerTypeAdapterFactory(new SetAsObjectAdapterFactory())
                .registerTypeAdapterFactory(new VendorPropertyMapAdapterFactory())
                .registerTypeAdapterFactory(new OmitEmptyAdapterFactory())
                .registerTypeAdapterFactory(new MethodCallArgAdapterFactory())
                .registerTypeAdapterFactory(new SingletonSetMethodCallAdapterFactory());

        ApiWebSocketMessageTypeAdapter.register(builder);
        InstantTypeAdapter.register(builder);
        DateTimePeriodTypeAdapter.register(builder);
        DurationAsMillisAdapter.register(builder);
        OffsetDateTimeTypeAdapter.register(builder);
        LocalDateTimeTypeAdapter.register(builder);
        ZoneIdTypeAdapter.register(builder);
        ResultReferenceTypeAdapter.register(builder);
        PatchObjectNullTypeAdapter.register(builder);
        TypeStateMapAdapter.register(builder);

        CapabilitiesDeserializer.register(builder);
        FilterDeserializer.register(builder);
        AccountCapabilitiesDeserializer.register(builder);
        GenericResponseDeserializer.register(builder);
        PrimaryAccountsDeserializer.register(builder);
        PushMessageDeserializer.register(builder);
        ResponseInvocationDeserializer.register(builder);
        WebSocketMessageDeserializer.register(builder);

        RequestInvocationTypeAdapter.register(builder);
        CapabilitiesSerializer.register(builder);
        FilterSerializer.register(builder);
        AccountCapabilitiesSerializer.register(builder);
        PrimaryAccountsSerializer.register(builder);
        ResponseInvocationSerializer.register(builder);
    }
}
