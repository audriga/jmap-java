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

package com.audriga.jmap.common.util;

import com.audriga.jmap.common.Utils;
import com.audriga.jmap.common.entity.AccountCapability;
import com.audriga.jmap.common.entity.Capability;
import com.audriga.jmap.common.entity.Identifiable;
import com.audriga.jmap.common.entity.filter.Filter;
import com.audriga.jmap.common.entity.filter.FilterCondition;
import com.audriga.jmap.common.entity.filter.MailboxFilterCondition;
import com.audriga.jmap.common.method.MethodCall;
import com.audriga.jmap.common.method.MethodErrorResponse;
import com.audriga.jmap.common.method.MethodResponse;
import com.google.common.collect.ImmutableBiMap;
import com.google.common.collect.ImmutableMap;
import com.google.common.io.Resources;
import com.google.gson.reflect.TypeToken;
import java.io.BufferedReader;
import java.io.IOException;
import java.lang.reflect.Type;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class Mapper {

    private static final Logger LOGGER = LoggerFactory.getLogger(Mapper.class);
    public static final ImmutableBiMap<String, Class<? extends MethodCall>> METHOD_CALLS = Mapper.get(MethodCall.class);
    public static final ImmutableBiMap<String, Class<? extends MethodResponse>> METHOD_RESPONSES =
            Mapper.get(MethodResponse.class);
    public static final ImmutableBiMap<String, Class<? extends MethodErrorResponse>> METHOD_ERROR_RESPONSES =
            Mapper.get(MethodErrorResponse.class);
    public static final ImmutableBiMap<String, Class<? extends Capability>> CAPABILITIES = Mapper.get(Capability.class);
    public static final ImmutableBiMap<String, Class<? extends AccountCapability>> ACCOUNT_CAPABILITIES =
            Mapper.get(AccountCapability.class);
    public static final ImmutableBiMap<String, Class<? extends Identifiable>> ENTITIES = Mapper.get(Identifiable.class);
    public static final ImmutableMap<Class<? extends Identifiable>, Class<FilterCondition<? extends Identifiable>>>
            ENTITY_TO_FILTER_CONDITION = getEntityToFilterConditionMap();
    public static final ImmutableMap<Type, Class<? extends Identifiable>> TYPE_TO_ENTITY_CLASS;

    static {
        final ImmutableMap.Builder<Type, Class<? extends Identifiable>> typeMapBuilder = new ImmutableMap.Builder<>();
        for (final Class<? extends Identifiable> clazz : ENTITY_TO_FILTER_CONDITION.keySet()) {
            typeMapBuilder.put(TypeToken.getParameterized(Filter.class, clazz).getType(), clazz);
        }
        TYPE_TO_ENTITY_CLASS = typeMapBuilder.build();
    }

    private Mapper() {}

    private static <T> ImmutableBiMap<String, Class<? extends T>> get(Class<T> type) {
        // Dedupe by key first so an identical entry seen twice is not treated as a conflict.
        final Map<String, Class<? extends T>> entries = new LinkedHashMap<>();
        for (final BufferedReader bufferedReader : getSystemResources(type)) {
            if (bufferedReader == null) {
                continue;
            }
            try {
                for (String line = bufferedReader.readLine(); line != null; line = bufferedReader.readLine()) {
                    final String[] parts = line.split(" ", 2);
                    if (parts.length == 2) {
                        final String name = parts[0];
                        try {
                            Class<? extends T> clazz = Class.forName(name).asSubclass(type);
                            final Class<? extends T> existing = entries.get(parts[1]);
                            if (existing != null && !existing.equals(clazz)) {
                                LOGGER.warn("Conflicting mapping for key {}: {} vs {}", parts[1], existing, clazz);
                            }
                            entries.put(parts[1], clazz);
                        } catch (ClassNotFoundException | ClassCastException e) {
                            LOGGER.warn("Mapping points to a class that doesn't exist {}", name);
                        }
                    }
                }
            } catch (IOException e) {
                LOGGER.warn("Unable to read system resource", e);
            }
        }
        final ImmutableBiMap.Builder<String, Class<? extends T>> builder = new ImmutableBiMap.Builder<>();
        entries.forEach(builder::put);
        final ImmutableBiMap<String, Class<? extends T>> map = builder.build();
        if (LOGGER.isWarnEnabled() && MapperLoggingUtils.isMissingWellKnown(map, type)) {
            LOGGER.warn(
                    "Some well known mappings are missing. Have you enabled resource merging for" + " {}?",
                    Utils.getFilenameFor(type));
        }
        return map;
    }

    private static <T> Iterable<BufferedReader> getSystemResources(final Class<T> type) {
        List<URL> urls = getSystemResourceUrls(type);
        if (urls.isEmpty()) {
            urls = getClassLoaderResourceUrls(type);
        }
        if (urls.isEmpty()) {
            LOGGER.error("Unable to find resources for type {}", type.getName());
            return Collections.emptyList();
        }
        return urls.stream()
                .map(url -> {
                    try {
                        return new BufferedReader(Resources.asCharSource(url, StandardCharsets.UTF_8)
                                .openStream());
                    } catch (IOException e) {
                        LOGGER.warn(
                                "Unable to to read mappings for type {} from url {}", type.getName(), url.toString());
                        return null;
                    }
                })
                .collect(Collectors.toList());
    }

    private static <T> List<URL> getSystemResourceUrls(Class<T> type) {
        try {
            return Collections.list(ClassLoader.getSystemResources(Utils.getFilenameFor(type)));
        } catch (IOException e) {
            LOGGER.warn("Unable to get SystemResources from ClassLoader", e);
            return Collections.emptyList();
        }
    }

    private static <T> List<URL> getClassLoaderResourceUrls(Class<T> type) {
        try {
            return Collections.list(Mapper.class.getClassLoader().getResources(Utils.getFilenameFor(type)));
        } catch (IOException e) {
            LOGGER.warn("Unable to get resources from ClassLoader", e);
            return Collections.emptyList();
        }
    }

    private static ImmutableBiMap<Class<? extends Identifiable>, Class<FilterCondition<? extends Identifiable>>>
            getEntityToFilterConditionMap() {
        // Same as get(): dedupe by key first so an identical entry seen twice is not a conflict.
        final Map<Class<? extends Identifiable>, Class<FilterCondition<? extends Identifiable>>> entries =
                new LinkedHashMap<>();
        for (final BufferedReader bufferedReader : getSystemResources(FilterCondition.class)) {
            if (bufferedReader == null) {
                continue;
            }
            try {
                for (String line = bufferedReader.readLine(); line != null; line = bufferedReader.readLine()) {
                    final String[] parts = line.split(" ", 2);
                    if (parts.length == 2) {
                        try {
                            final Class<? extends Identifiable> entityClass =
                                    Class.forName(parts[0]).asSubclass(Identifiable.class);
                            final Class<FilterCondition<? extends Identifiable>> filterConditionClass =
                                    (Class<FilterCondition<? extends Identifiable>>)
                                            Class.forName(parts[1]).asSubclass(FilterCondition.class);
                            final Class<FilterCondition<? extends Identifiable>> existing = entries.get(entityClass);
                            if (existing != null && !existing.equals(filterConditionClass)) {
                                LOGGER.warn(
                                        "Conflicting FilterCondition mapping for {}: {} vs {}",
                                        entityClass,
                                        existing,
                                        filterConditionClass);
                            }
                            entries.put(entityClass, filterConditionClass);
                        } catch (ClassNotFoundException | ClassCastException e) {
                            LOGGER.warn(
                                    "Unable to create Entity to FilterCondition mapping for {} and" + " {}",
                                    parts[0],
                                    parts[1]);
                        }
                    }
                }
            } catch (IOException e) {
                LOGGER.warn("Unable to read system resource", e);
            }
        }
        final ImmutableBiMap.Builder<Class<? extends Identifiable>, Class<FilterCondition<? extends Identifiable>>>
                builder = new ImmutableBiMap.Builder<>();
        entries.forEach(builder::put);
        final ImmutableBiMap<Class<? extends Identifiable>, Class<FilterCondition<? extends Identifiable>>> map =
                builder.build();
        if (LOGGER.isWarnEnabled() && !map.containsValue(MailboxFilterCondition.class)) {
            LOGGER.warn(
                    "Some well known mappings are missing. Have you enabled resource merging for" + " {}?",
                    Utils.getFilenameFor(Identifiable.class));
        }
        return map;
    }
}
