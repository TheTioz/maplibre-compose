#include <algorithm>
#include <array>
#include <limits>
#include <optional>
#include <stdexcept>
#include <vector>

#include <mbgl/map/map.hpp>
#include <mbgl/map/map_options.hpp>
#include <mbgl/storage/file_source.hpp>
#include <mbgl/storage/file_source_manager.hpp>
#include <mbgl/storage/resource_options.hpp>
#include <mbgl/style/conversion/json.hpp>
#include <mbgl/style/expression/value.hpp>
#include <mbgl/style/layer.hpp>
#include <mbgl/style/layers/background_layer.hpp>
#include <mbgl/style/layers/circle_layer.hpp>
#include <mbgl/style/layers/fill_extrusion_layer.hpp>
#include <mbgl/style/layers/fill_layer.hpp>
#include <mbgl/style/layers/heatmap_layer.hpp>
#include <mbgl/style/layers/hillshade_layer.hpp>
#include <mbgl/style/layers/line_layer.hpp>
#include <mbgl/style/layers/raster_layer.hpp>
#include <mbgl/style/layers/symbol_layer.hpp>
#include <mbgl/style/source.hpp>
#include <mbgl/style/sources/geojson_source.hpp>
#include <mbgl/style/sources/geojson_source_impl.hpp>
#include <mbgl/style/sources/image_source.hpp>
#include <mbgl/style/sources/raster_dem_source.hpp>
#include <mbgl/style/sources/raster_source.hpp>
#include <mbgl/style/sources/vector_source.hpp>
#include <mbgl/style/style.hpp>
#include <mbgl/util/client_options.hpp>
#include <mbgl/util/geojson.hpp>
#include <mbgl/util/image.hpp>
#include <mbgl/util/premultiply.hpp>
#include <mbgl/util/rapidjson.hpp>

#include <jni.h>
#include <rapidjson/stringbuffer.h>
#include <rapidjson/writer.h>
#include <smjni/java_exception.h>
#include <smjni/java_string.h>

#include <MapLibreMap_class.h>

#include "conversions.hpp"
#include "java_classes.hpp"
#include "jni_map_observer.hpp"

#pragma mark - Helpers

struct MapWrapper {
  std::unique_ptr<mbgl::Map> map;
  std::unique_ptr<maplibre_jni::JniMapObserver> observer;

  MapWrapper(mbgl::Map* map, maplibre_jni::JniMapObserver* observer)
      : map(map), observer(observer) {}

  ~MapWrapper() {
    // mbgl::Map stores the observer by reference, so the observer must stay
    // alive until the map has finished tearing down.
    map.reset();
    observer.reset();
  }
};

template <typename Func>
auto withMapWrapper(JNIEnv* env, jMapLibreMap map, Func&& func)
  -> decltype(func(std::declval<MapWrapper*>())) {
  using ReturnType = decltype(func(std::declval<MapWrapper*>()));
  try {
    auto ptr =
      java_classes::get<MapLibreMap_class>().getNativePointer(env, map);
    if (ptr == 0) {
      if constexpr (!std::is_void_v<ReturnType>) {
        return ReturnType{};
      } else {
        return;
      }
    }
    // NOLINTNEXTLINE(cppcoreguidelines-pro-type-reinterpret-cast)
    auto* wrapper = reinterpret_cast<MapWrapper*>(ptr);
    if (wrapper == nullptr || wrapper->map == nullptr) {
      if constexpr (!std::is_void_v<ReturnType>) {
        return ReturnType{};
      } else {
        return;
      }
    }
    return std::forward<Func>(func)(wrapper);
  } catch (const std::exception& e) {
    smjni::java_exception::translate(env, e);
    if constexpr (!std::is_void_v<ReturnType>) return ReturnType{};
  }
}

namespace {

auto parseGeoJsonOrThrow(const std::string& json) -> mbgl::GeoJSON {
  try {
    return mapbox::geojson::parse(json);
  } catch (const std::exception& e) {
    throw std::runtime_error(
      std::string("Failed to parse GeoJSON payload: ") + e.what()
    );
  }
}

auto toTileCoordinateSystem(jint value) -> mbgl::Tileset::Scheme {
  return value == 1 ? mbgl::Tileset::Scheme::TMS : mbgl::Tileset::Scheme::XYZ;
}

template <class Writer>
void writeJsonValue(Writer& writer, const mbgl::Value& value) {
  value.match(
    [&writer](const mbgl::NullValue&) { writer.Null(); },
    [&writer](bool booleanValue) { writer.Bool(booleanValue); },
    [&writer](uint64_t unsignedValue) { writer.Uint64(unsignedValue); },
    [&writer](int64_t signedValue) { writer.Int64(signedValue); },
    [&writer](double doubleValue) { writer.Double(doubleValue); },
    [&writer](const std::string& stringValue) {
      writer.String(
        stringValue.c_str(),
        static_cast<rapidjson::SizeType>(stringValue.size())
      );
    },
    [&writer](const mapbox::base::ValueArray& arrayValue) {
      writer.StartArray();
      for (const auto& entry : arrayValue) {
        writeJsonValue(writer, entry);
      }
      writer.EndArray();
    },
    [&writer](const mapbox::base::ValueObject& objectValue) {
      writer.StartObject();
      for (const auto& [key, entry] : objectValue) {
        writer.Key(key.c_str(), static_cast<rapidjson::SizeType>(key.size()));
        writeJsonValue(writer, entry);
      }
      writer.EndObject();
    }
  );
}

auto toJsonString(const mbgl::Value& value) -> std::string {
  rapidjson::StringBuffer buffer;
  rapidjson::Writer<rapidjson::StringBuffer> writer(buffer);
  writeJsonValue(writer, value);
  return buffer.GetString();
}

auto toJavaStringArray(JNIEnv* env, const std::vector<std::string>& values)
  -> jobject {
  auto* stringClass = env->FindClass("java/lang/String");
  auto result = env->NewObjectArray(
    static_cast<jsize>(values.size()), stringClass, nullptr
  );
  for (jsize i = 0; i < static_cast<jsize>(values.size()); ++i) {
    auto javaString =
      smjni::java_string_create(env, values[static_cast<size_t>(i)]);
    env->SetObjectArrayElement(result, i, javaString.c_ptr());
  }
  return static_cast<jobject>(result);
}

auto toUint8Clamped(jint value) -> uint8_t {
  return static_cast<uint8_t>(std::clamp(value, 0, 255));
}

auto toUint16Clamped(jint value) -> uint16_t {
  return static_cast<uint16_t>(std::clamp(value, 0, 65535));
}

auto parseTileUrlsOrThrow(const std::string& sourceData)
  -> std::vector<std::string> {
  mbgl::JSDocument document;
  document.Parse<0>(sourceData.c_str());
  if (document.HasParseError()) {
    throw std::runtime_error(
      "Failed to parse tile source list JSON: " +
      mbgl::formatJSONParseError(document)
    );
  }
  if (!document.IsArray()) {
    throw std::runtime_error("Tile source data must be a JSON array");
  }

  std::vector<std::string> tiles;
  tiles.reserve(document.Size());
  for (const auto& tile : document.GetArray()) {
    if (!tile.IsString()) {
      throw std::runtime_error("Tile source list entries must be strings");
    }
    tiles.push_back(tile.GetString());
  }
  return tiles;
}

auto makeTileSourceData(
  const std::string& sourceData, jboolean isTileSet, jint minZoom, jint maxZoom,
  jint tileCoordinateSystem, const std::string& attributionHtml,
  jdouble bboxNorth, jdouble bboxEast, jdouble bboxSouth, jdouble bboxWest,
  jboolean hasBoundingBox
) -> mbgl::variant<std::string, mbgl::Tileset> {
  if (isTileSet == JNI_FALSE) {
    return sourceData;
  }
  mbgl::Tileset tileSet(parseTileUrlsOrThrow(sourceData));
  tileSet.zoomRange = {toUint8Clamped(minZoom), toUint8Clamped(maxZoom)};
  tileSet.scheme = toTileCoordinateSystem(tileCoordinateSystem);
  tileSet.attribution = attributionHtml;
  if (hasBoundingBox != JNI_FALSE) {
    tileSet.bounds = mbgl::LatLngBounds::hull(
      mbgl::LatLng(bboxSouth, bboxWest), mbgl::LatLng(bboxNorth, bboxEast)
    );
  }
  return tileSet;
}

auto toRasterDemEncoding(jint demEncoding) -> mbgl::Tileset::DEMEncoding {
  switch (demEncoding) {
    case 0:
      return mbgl::Tileset::DEMEncoding::Mapbox;
    case 1:
      return mbgl::Tileset::DEMEncoding::Terrarium;
    default:
      throw std::runtime_error("Unsupported raster-dem encoding value");
  }
}

auto makeImageCoordinates(
  jdouble topLeftLat, jdouble topLeftLon, jdouble topRightLat,
  jdouble topRightLon, jdouble bottomRightLat, jdouble bottomRightLon,
  jdouble bottomLeftLat, jdouble bottomLeftLon
) -> std::array<mbgl::LatLng, 4> {
  return {
    mbgl::LatLng(topLeftLat, topLeftLon),
    mbgl::LatLng(topRightLat, topRightLon),
    mbgl::LatLng(bottomRightLat, bottomRightLon),
    mbgl::LatLng(bottomLeftLat, bottomLeftLon),
  };
}

auto toPremultipliedImageOrThrow(
  JNIEnv* env, jint width, jint height, jintArray pixels
) -> mbgl::PremultipliedImage {
  if (width <= 0 || height <= 0) {
    throw std::runtime_error("Image dimensions must be positive");
  }
  const jsize expectedLength = static_cast<jsize>(width * height);
  const jsize actualLength = env->GetArrayLength(pixels);
  if (actualLength != expectedLength) {
    throw std::runtime_error(
      "Pixel array length does not match image dimensions"
    );
  }

  std::vector<jint> argbPixels(static_cast<size_t>(actualLength));
  env->GetIntArrayRegion(pixels, 0, actualLength, argbPixels.data());

  mbgl::UnassociatedImage image(
    mbgl::Size{
      static_cast<uint32_t>(width),
      static_cast<uint32_t>(height),
    }
  );

  for (size_t index = 0; index < argbPixels.size(); ++index) {
    const uint32_t pixel = static_cast<uint32_t>(argbPixels[index]);
    image.data[index * 4] = static_cast<uint8_t>((pixel >> 16) & 0xFF);     // R
    image.data[index * 4 + 1] = static_cast<uint8_t>((pixel >> 8) & 0xFF);  // G
    image.data[index * 4 + 2] = static_cast<uint8_t>(pixel & 0xFF);         // B
    image.data[index * 4 + 3] =
      static_cast<uint8_t>((pixel >> 24) & 0xFF);  // A
  }

  return mbgl::util::premultiply(std::move(image));
}

auto getGeoJsonSourceOrThrow(
  mbgl::style::Style& style, const std::string& sourceId
) -> mbgl::style::GeoJSONSource* {
  auto* source = style.getSource(sourceId);
  if (!source) {
    throw std::runtime_error("Source '" + sourceId + "' does not exist");
  }
  auto* geoJsonSource = source->as<mbgl::style::GeoJSONSource>();
  if (!geoJsonSource) {
    throw std::runtime_error(
      "Source '" + sourceId + "' is not a GeoJSON source"
    );
  }
  return geoJsonSource;
}

auto getImageSourceOrThrow(
  mbgl::style::Style& style, const std::string& sourceId
) -> mbgl::style::ImageSource* {
  auto* source = style.getSource(sourceId);
  if (!source) {
    throw std::runtime_error("Source '" + sourceId + "' does not exist");
  }
  auto* imageSource = source->as<mbgl::style::ImageSource>();
  if (!imageSource) {
    throw std::runtime_error(
      "Source '" + sourceId + "' is not an image source"
    );
  }
  return imageSource;
}

auto getLayerOrThrow(mbgl::style::Style& style, const std::string& layerId)
  -> mbgl::style::Layer* {
  auto* layer = style.getLayer(layerId);
  if (!layer) {
    throw std::runtime_error("Layer '" + layerId + "' does not exist");
  }
  return layer;
}

auto toOptionalCppString(JNIEnv* env, jstring value)
  -> std::optional<std::string> {
  if (value == nullptr) return std::nullopt;
  return smjni::java_string_to_cpp(env, value);
}

template <typename LayerType>
void addStyleLayerWithSource(
  JNIEnv* env, jMapLibreMap map, jstring id, jstring sourceId,
  jstring beforeLayerId
) {
  withMapWrapper(env, map, [env, id, sourceId, beforeLayerId](auto wrapper) {
    auto layerId = smjni::java_string_to_cpp(env, id);
    auto source = smjni::java_string_to_cpp(env, sourceId);
    auto before = toOptionalCppString(env, beforeLayerId);
    wrapper->map->getStyle().addLayer(
      std::make_unique<LayerType>(layerId, source), before
    );
  });
}

template <typename LayerType>
void addStyleLayerWithoutSource(
  JNIEnv* env, jMapLibreMap map, jstring id, jstring beforeLayerId
) {
  withMapWrapper(env, map, [env, id, beforeLayerId](auto wrapper) {
    auto layerId = smjni::java_string_to_cpp(env, id);
    auto before = toOptionalCppString(env, beforeLayerId);
    wrapper->map->getStyle().addLayer(
      std::make_unique<LayerType>(layerId), before
    );
  });
}

}  // namespace

#pragma mark - Rendering

// TODO: wrap StillImageCallback
// using StillImageCallback = std::function<void(std::exception_ptr)>;
// void renderStill(StillImageCallback);
// void renderStill(const CameraOptions&, MapDebugOptions, StillImageCallback);

void JNICALL MapLibreMap_class::triggerRepaint(JNIEnv* env, jMapLibreMap map) {
  withMapWrapper(env, map, [](auto wrapper) {
    wrapper->map->triggerRepaint();
  });
}

#pragma mark - Style

// TODO: wrap style::Style
// style::Style& getStyle();
// const style::Style& getStyle() const;
// void setStyle(std::unique_ptr<style::Style>);

void JNICALL
MapLibreMap_class::loadStyleURL(JNIEnv* env, jMapLibreMap map, jstring url) {
  withMapWrapper(env, map, [env, url](auto wrapper) {
    wrapper->map->getStyle().loadURL(smjni::java_string_to_cpp(env, url));
  });
}

void JNICALL
MapLibreMap_class::loadStyleJSON(JNIEnv* env, jMapLibreMap map, jstring json) {
  withMapWrapper(env, map, [env, json](auto wrapper) {
    wrapper->map->getStyle().loadJSON(smjni::java_string_to_cpp(env, json));
  });
}

auto JNICALL MapLibreMap_class::getStyleJSON(JNIEnv* env, jMapLibreMap map)
  -> jstring {
  return withMapWrapper(env, map, [env](auto wrapper) {
    return smjni::java_string_create(env, wrapper->map->getStyle().getJSON())
      .release();
  });
}

auto JNICALL
MapLibreMap_class::getStyleSourceIdsNative(JNIEnv* env, jMapLibreMap map)
  -> jobject {
  return withMapWrapper(env, map, [env](auto wrapper) {
    std::vector<std::string> sourceIds;
    for (const auto* source : wrapper->map->getStyle().getSources()) {
      sourceIds.push_back(source->getID());
    }
    return toJavaStringArray(env, sourceIds);
  });
}

auto JNICALL
MapLibreMap_class::hasStyleSource(JNIEnv* env, jMapLibreMap map, jstring id)
  -> jboolean {
  return withMapWrapper(env, map, [env, id](auto wrapper) {
    auto sourceId = smjni::java_string_to_cpp(env, id);
    return static_cast<jboolean>(
      wrapper->map->getStyle().getSource(sourceId) != nullptr
    );
  });
}

auto JNICALL
MapLibreMap_class::getStyleSourceJSON(JNIEnv* env, jMapLibreMap map, jstring id)
  -> jstring {
  return withMapWrapper(env, map, [env, id](auto wrapper) {
    auto sourceId = smjni::java_string_to_cpp(env, id);
    if (wrapper->map->getStyle().getSource(sourceId) == nullptr) {
      return static_cast<jstring>(nullptr);
    }
    auto styleJson = wrapper->map->getStyle().getJSON();
    mbgl::JSDocument document;
    document.Parse<0>(styleJson.c_str());
    if (document.HasParseError() || !document.IsObject()) {
      return static_cast<jstring>(nullptr);
    }
    auto sourcesIt = document.FindMember("sources");
    if (sourcesIt == document.MemberEnd() || !sourcesIt->value.IsObject()) {
      return static_cast<jstring>(nullptr);
    }
    auto sourceIt = sourcesIt->value.FindMember(sourceId.c_str());
    if (sourceIt == sourcesIt->value.MemberEnd()) {
      return static_cast<jstring>(nullptr);
    }
    rapidjson::StringBuffer buffer;
    rapidjson::Writer<rapidjson::StringBuffer> writer(buffer);
    sourceIt->value.Accept(writer);
    return smjni::java_string_create(env, std::string(buffer.GetString()))
      .release();
  });
}

auto JNICALL
MapLibreMap_class::getStyleLayerIdsNative(JNIEnv* env, jMapLibreMap map)
  -> jobject {
  return withMapWrapper(env, map, [env](auto wrapper) {
    std::vector<std::string> layerIds;
    for (const auto* layer : wrapper->map->getStyle().getLayers()) {
      layerIds.push_back(layer->getID());
    }
    return toJavaStringArray(env, layerIds);
  });
}

auto JNICALL
MapLibreMap_class::getStyleLayerJSON(JNIEnv* env, jMapLibreMap map, jstring id)
  -> jstring {
  return withMapWrapper(env, map, [env, id](auto wrapper) {
    auto layerId = smjni::java_string_to_cpp(env, id);
    const auto* layer = wrapper->map->getStyle().getLayer(layerId);
    if (layer == nullptr) return static_cast<jstring>(nullptr);
    return smjni::java_string_create(env, toJsonString(layer->serialize()))
      .release();
  });
}

void JNICALL MapLibreMap_class::addGeoJsonSource(
  JNIEnv* env, jMapLibreMap map, jstring id, jstring data, jboolean isUri,
  jint minZoom, jint maxZoom, jint buffer, jdouble tolerance,
  jboolean lineMetrics, jboolean cluster, jint clusterRadius,
  jint clusterMaxZoom, jint clusterMinPoints
) {
  withMapWrapper(
    env, map,
    [env, id, data, isUri, minZoom, maxZoom, buffer, tolerance, lineMetrics,
     cluster, clusterRadius, clusterMaxZoom, clusterMinPoints](auto wrapper) {
      auto sourceId = smjni::java_string_to_cpp(env, id);
      auto sourceData = smjni::java_string_to_cpp(env, data);

      auto options = mbgl::makeMutable<mbgl::style::GeoJSONOptions>();
      options->minzoom = toUint8Clamped(minZoom);
      options->maxzoom = toUint8Clamped(maxZoom);
      options->buffer = toUint16Clamped(buffer);
      options->tolerance = tolerance;
      options->lineMetrics = lineMetrics != JNI_FALSE;
      options->cluster = cluster != JNI_FALSE;
      options->clusterRadius = toUint16Clamped(clusterRadius);
      options->clusterMaxZoom = toUint8Clamped(clusterMaxZoom);
      options->clusterMinPoints =
        static_cast<size_t>(std::max(clusterMinPoints, 0));

      auto source = std::make_unique<mbgl::style::GeoJSONSource>(
        sourceId, std::move(options)
      );
      if (isUri != JNI_FALSE)
        source->setURL(sourceData);
      else
        source->setGeoJSON(parseGeoJsonOrThrow(sourceData));
      wrapper->map->getStyle().addSource(std::move(source));
    }
  );
}

void JNICALL MapLibreMap_class::setGeoJsonSourceData(
  JNIEnv* env, jMapLibreMap map, jstring id, jstring data, jboolean isUri
) {
  withMapWrapper(env, map, [env, id, data, isUri](auto wrapper) {
    auto sourceId = smjni::java_string_to_cpp(env, id);
    auto sourceData = smjni::java_string_to_cpp(env, data);
    auto& style = wrapper->map->getStyle();
    auto* source = getGeoJsonSourceOrThrow(style, sourceId);
    if (isUri != JNI_FALSE)
      source->setURL(sourceData);
    else
      source->setGeoJSON(parseGeoJsonOrThrow(sourceData));
  });
}

void JNICALL MapLibreMap_class::addRasterSource(
  JNIEnv* env, jMapLibreMap map, jstring id, jstring sourceData,
  jboolean isTileSet, jint tileSize, jint minZoom, jint maxZoom,
  jint tileCoordinateSystem, jstring attributionHtml, jdouble bboxNorth,
  jdouble bboxEast, jdouble bboxSouth, jdouble bboxWest, jboolean hasBoundingBox
) {
  withMapWrapper(
    env, map,
    [env, id, sourceData, isTileSet, tileSize, minZoom, maxZoom,
     tileCoordinateSystem, attributionHtml, bboxNorth, bboxEast, bboxSouth,
     bboxWest, hasBoundingBox](auto wrapper) {
      auto sourceId = smjni::java_string_to_cpp(env, id);
      auto sourceDataStr = smjni::java_string_to_cpp(env, sourceData);
      auto attribution = smjni::java_string_to_cpp(env, attributionHtml);
      auto source = std::make_unique<mbgl::style::RasterSource>(
        sourceId,
        makeTileSourceData(
          sourceDataStr, isTileSet, minZoom, maxZoom, tileCoordinateSystem,
          attribution, bboxNorth, bboxEast, bboxSouth, bboxWest, hasBoundingBox
        ),
        toUint16Clamped(tileSize)
      );
      wrapper->map->getStyle().addSource(std::move(source));
    }
  );
}

void JNICALL MapLibreMap_class::addVectorSource(
  JNIEnv* env, jMapLibreMap map, jstring id, jstring sourceData,
  jboolean isTileSet, jint minZoom, jint maxZoom, jint tileCoordinateSystem,
  jstring attributionHtml, jdouble bboxNorth, jdouble bboxEast,
  jdouble bboxSouth, jdouble bboxWest, jboolean hasBoundingBox
) {
  withMapWrapper(
    env, map,
    [env, id, sourceData, isTileSet, minZoom, maxZoom, tileCoordinateSystem,
     attributionHtml, bboxNorth, bboxEast, bboxSouth, bboxWest,
     hasBoundingBox](auto wrapper) {
      auto sourceId = smjni::java_string_to_cpp(env, id);
      auto sourceDataStr = smjni::java_string_to_cpp(env, sourceData);
      std::unique_ptr<mbgl::style::VectorSource> source;
      if (isTileSet == JNI_FALSE) {
        source =
          std::make_unique<mbgl::style::VectorSource>(sourceId, sourceDataStr);
      } else {
        auto attribution = smjni::java_string_to_cpp(env, attributionHtml);
        source = std::make_unique<mbgl::style::VectorSource>(
          sourceId,
          makeTileSourceData(
            sourceDataStr, isTileSet, minZoom, maxZoom, tileCoordinateSystem,
            attribution, bboxNorth, bboxEast, bboxSouth, bboxWest,
            hasBoundingBox
          ),
          static_cast<float>(maxZoom), static_cast<float>(minZoom)
        );
      }
      wrapper->map->getStyle().addSource(std::move(source));
    }
  );
}

void JNICALL MapLibreMap_class::addRasterDemSource(
  JNIEnv* env, jMapLibreMap map, jstring id, jstring sourceData,
  jboolean isTileSet, jint tileSize, jint minZoom, jint maxZoom,
  jint tileCoordinateSystem, jstring attributionHtml, jdouble bboxNorth,
  jdouble bboxEast, jdouble bboxSouth, jdouble bboxWest,
  jboolean hasBoundingBox, jint demEncoding
) {
  withMapWrapper(
    env, map,
    [env, id, sourceData, isTileSet, tileSize, minZoom, maxZoom,
     tileCoordinateSystem, attributionHtml, bboxNorth, bboxEast, bboxSouth,
     bboxWest, hasBoundingBox, demEncoding](auto wrapper) {
      auto sourceId = smjni::java_string_to_cpp(env, id);
      auto sourceDataStr = smjni::java_string_to_cpp(env, sourceData);
      auto attribution = smjni::java_string_to_cpp(env, attributionHtml);
      mbgl::style::RasterDEMOptions options;
      options.encoding = toRasterDemEncoding(demEncoding);
      auto source = std::make_unique<mbgl::style::RasterDEMSource>(
        sourceId,
        makeTileSourceData(
          sourceDataStr, isTileSet, minZoom, maxZoom, tileCoordinateSystem,
          attribution, bboxNorth, bboxEast, bboxSouth, bboxWest, hasBoundingBox
        ),
        toUint16Clamped(tileSize), options
      );
      wrapper->map->getStyle().addSource(std::move(source));
    }
  );
}

void JNICALL MapLibreMap_class::addImageSource(
  JNIEnv* env, jMapLibreMap map, jstring id, jdouble topLeftLat,
  jdouble topLeftLon, jdouble topRightLat, jdouble topRightLon,
  jdouble bottomRightLat, jdouble bottomRightLon, jdouble bottomLeftLat,
  jdouble bottomLeftLon
) {
  withMapWrapper(
    env, map,
    [env, id, topLeftLat, topLeftLon, topRightLat, topRightLon, bottomRightLat,
     bottomRightLon, bottomLeftLat, bottomLeftLon](auto wrapper) {
      auto sourceId = smjni::java_string_to_cpp(env, id);
      auto source = std::make_unique<mbgl::style::ImageSource>(
        sourceId, makeImageCoordinates(
                    topLeftLat, topLeftLon, topRightLat, topRightLon,
                    bottomRightLat, bottomRightLon, bottomLeftLat, bottomLeftLon
                  )
      );
      wrapper->map->getStyle().addSource(std::move(source));
    }
  );
}

void JNICALL MapLibreMap_class::setImageSourceUri(
  JNIEnv* env, jMapLibreMap map, jstring id, jstring uri
) {
  withMapWrapper(env, map, [env, id, uri](auto wrapper) {
    auto sourceId = smjni::java_string_to_cpp(env, id);
    auto sourceUri = smjni::java_string_to_cpp(env, uri);
    auto* source = getImageSourceOrThrow(wrapper->map->getStyle(), sourceId);
    source->setURL(sourceUri);
  });
}

void JNICALL MapLibreMap_class::setImageSourceImage(
  JNIEnv* env, jMapLibreMap map, jstring id, jint width, jint height,
  jintArray pixels
) {
  withMapWrapper(env, map, [env, id, width, height, pixels](auto wrapper) {
    auto sourceId = smjni::java_string_to_cpp(env, id);
    auto* source = getImageSourceOrThrow(wrapper->map->getStyle(), sourceId);
    source->setImage(toPremultipliedImageOrThrow(env, width, height, pixels));
  });
}

void JNICALL MapLibreMap_class::setImageSourceBounds(
  JNIEnv* env, jMapLibreMap map, jstring id, jdouble topLeftLat,
  jdouble topLeftLon, jdouble topRightLat, jdouble topRightLon,
  jdouble bottomRightLat, jdouble bottomRightLon, jdouble bottomLeftLat,
  jdouble bottomLeftLon
) {
  withMapWrapper(
    env, map,
    [env, id, topLeftLat, topLeftLon, topRightLat, topRightLon, bottomRightLat,
     bottomRightLon, bottomLeftLat, bottomLeftLon](auto wrapper) {
      auto sourceId = smjni::java_string_to_cpp(env, id);
      auto* source = getImageSourceOrThrow(wrapper->map->getStyle(), sourceId);
      source->setCoordinates(makeImageCoordinates(
        topLeftLat, topLeftLon, topRightLat, topRightLon, bottomRightLat,
        bottomRightLon, bottomLeftLat, bottomLeftLon
      ));
    }
  );
}

void JNICALL MapLibreMap_class::removeStyleSource(
  JNIEnv* env, jMapLibreMap map, jstring id
) {
  withMapWrapper(env, map, [env, id](auto wrapper) {
    auto sourceId = smjni::java_string_to_cpp(env, id);
    wrapper->map->getStyle().removeSource(sourceId);
  });
}

void JNICALL MapLibreMap_class::addBackgroundLayer(
  JNIEnv* env, jMapLibreMap map, jstring id, jstring beforeLayerId
) {
  addStyleLayerWithoutSource<mbgl::style::BackgroundLayer>(
    env, map, id, beforeLayerId
  );
}

void JNICALL MapLibreMap_class::addCircleLayer(
  JNIEnv* env, jMapLibreMap map, jstring id, jstring sourceId,
  jstring beforeLayerId
) {
  addStyleLayerWithSource<mbgl::style::CircleLayer>(
    env, map, id, sourceId, beforeLayerId
  );
}

void JNICALL MapLibreMap_class::addFillLayer(
  JNIEnv* env, jMapLibreMap map, jstring id, jstring sourceId,
  jstring beforeLayerId
) {
  addStyleLayerWithSource<mbgl::style::FillLayer>(
    env, map, id, sourceId, beforeLayerId
  );
}

void JNICALL MapLibreMap_class::addFillExtrusionLayer(
  JNIEnv* env, jMapLibreMap map, jstring id, jstring sourceId,
  jstring beforeLayerId
) {
  addStyleLayerWithSource<mbgl::style::FillExtrusionLayer>(
    env, map, id, sourceId, beforeLayerId
  );
}

void JNICALL MapLibreMap_class::addHeatmapLayer(
  JNIEnv* env, jMapLibreMap map, jstring id, jstring sourceId,
  jstring beforeLayerId
) {
  addStyleLayerWithSource<mbgl::style::HeatmapLayer>(
    env, map, id, sourceId, beforeLayerId
  );
}

void JNICALL MapLibreMap_class::addHillshadeLayer(
  JNIEnv* env, jMapLibreMap map, jstring id, jstring sourceId,
  jstring beforeLayerId
) {
  addStyleLayerWithSource<mbgl::style::HillshadeLayer>(
    env, map, id, sourceId, beforeLayerId
  );
}

void JNICALL MapLibreMap_class::addLineLayer(
  JNIEnv* env, jMapLibreMap map, jstring id, jstring sourceId,
  jstring beforeLayerId
) {
  addStyleLayerWithSource<mbgl::style::LineLayer>(
    env, map, id, sourceId, beforeLayerId
  );
}

void JNICALL MapLibreMap_class::addRasterLayer(
  JNIEnv* env, jMapLibreMap map, jstring id, jstring sourceId,
  jstring beforeLayerId
) {
  addStyleLayerWithSource<mbgl::style::RasterLayer>(
    env, map, id, sourceId, beforeLayerId
  );
}

void JNICALL MapLibreMap_class::addSymbolLayer(
  JNIEnv* env, jMapLibreMap map, jstring id, jstring sourceId,
  jstring beforeLayerId
) {
  addStyleLayerWithSource<mbgl::style::SymbolLayer>(
    env, map, id, sourceId, beforeLayerId
  );
}

void JNICALL
MapLibreMap_class::removeStyleLayer(JNIEnv* env, jMapLibreMap map, jstring id) {
  withMapWrapper(env, map, [env, id](auto wrapper) {
    auto layerId = smjni::java_string_to_cpp(env, id);
    wrapper->map->getStyle().removeLayer(layerId);
  });
}

void JNICALL MapLibreMap_class::setStyleLayerProperty(
  JNIEnv* env, jMapLibreMap map, jstring layerId, jstring propertyName,
  jstring valueJson
) {
  withMapWrapper(
    env, map, [env, layerId, propertyName, valueJson](auto wrapper) {
      auto id = smjni::java_string_to_cpp(env, layerId);
      auto property = smjni::java_string_to_cpp(env, propertyName);
      auto json = smjni::java_string_to_cpp(env, valueJson);
      auto& style = wrapper->map->getStyle();
      auto* layer = getLayerOrThrow(style, id);

      mbgl::JSDocument document;
      document.Parse<0>(json.c_str());
      if (document.HasParseError()) {
        throw std::runtime_error(
          "Failed to parse style property value for '" + property +
          "': " + mbgl::formatJSONParseError(document)
        );
      }
      const auto* rootValue = static_cast<const mbgl::JSValue*>(&document);
      if (auto setError = layer->setProperty(
            property, mbgl::style::conversion::Convertible(rootValue)
          )) {
        throw std::runtime_error(
          "Failed to set property '" + property + "' on layer '" + id +
          "': " + setError->message
        );
      }
    }
  );
}

auto JNICALL MapLibreMap_class::getGeoJsonClusterExpansionZoom(
  JNIEnv* env, jMapLibreMap map, jstring sourceId, jlong clusterId
) -> jdouble {
  return withMapWrapper(env, map, [env, sourceId, clusterId](auto wrapper) {
    auto source = smjni::java_string_to_cpp(env, sourceId);
    auto* geoJsonSource =
      getGeoJsonSourceOrThrow(wrapper->map->getStyle(), source);
    auto data = geoJsonSource->impl().getData().lock();
    if (!data) return 0.0;
    return static_cast<double>(
      data->getClusterExpansionZoom(static_cast<std::uint32_t>(clusterId))
    );
  });
}

auto JNICALL MapLibreMap_class::getGeoJsonClusterChildren(
  JNIEnv* env, jMapLibreMap map, jstring sourceId, jlong clusterId
) -> jstring {
  return withMapWrapper(env, map, [env, sourceId, clusterId](auto wrapper) {
    auto source = smjni::java_string_to_cpp(env, sourceId);
    auto* geoJsonSource =
      getGeoJsonSourceOrThrow(wrapper->map->getStyle(), source);
    auto data = geoJsonSource->impl().getData().lock();
    if (!data) {
      return smjni::java_string_create(
               env, mapbox::geojson::stringify(
                      mbgl::GeoJSON(mbgl::FeatureCollection{})
                    )
      )
        .release();
    }
    return smjni::java_string_create(
             env, mapbox::geojson::stringify(
                    mbgl::GeoJSON(
                      data->getChildren(static_cast<std::uint32_t>(clusterId))
                    )
                  )
    )
      .release();
  });
}

auto JNICALL MapLibreMap_class::getGeoJsonClusterLeaves(
  JNIEnv* env, jMapLibreMap map, jstring sourceId, jlong clusterId, jlong limit,
  jlong offset
) -> jstring {
  return withMapWrapper(
    env, map, [env, sourceId, clusterId, limit, offset](auto wrapper) {
      auto source = smjni::java_string_to_cpp(env, sourceId);
      auto* geoJsonSource =
        getGeoJsonSourceOrThrow(wrapper->map->getStyle(), source);
      auto data = geoJsonSource->impl().getData().lock();
      if (!data) {
        return smjni::java_string_create(
                 env, mapbox::geojson::stringify(
                        mbgl::GeoJSON(mbgl::FeatureCollection{})
                      )
        )
          .release();
      }
      const auto leaves = data->getLeaves(
        static_cast<std::uint32_t>(clusterId),
        static_cast<std::uint32_t>(std::max<jlong>(0, limit)),
        static_cast<std::uint32_t>(std::max<jlong>(0, offset))
      );
      return smjni::java_string_create(
               env, mapbox::geojson::stringify(mbgl::GeoJSON(leaves))
      )
        .release();
    }
  );
}

#pragma mark - Transitions

void JNICALL
MapLibreMap_class::cancelTransitions(JNIEnv* env, jMapLibreMap map) {
  withMapWrapper(env, map, [](auto wrapper) {
    wrapper->map->cancelTransitions();
  });
}

void JNICALL MapLibreMap_class::setGestureInProgressNative(
  JNIEnv* env, jMapLibreMap map, jboolean inProgress
) {
  withMapWrapper(env, map, [inProgress](auto wrapper) {
    wrapper->map->setGestureInProgress(inProgress != JNI_FALSE);
  });
}

auto JNICALL
MapLibreMap_class::isGestureInProgressNative(JNIEnv* env, jMapLibreMap map)
  -> jboolean {
  return withMapWrapper(env, map, [](auto wrapper) {
    return static_cast<jboolean>(wrapper->map->isGestureInProgress());
  });
}

auto JNICALL MapLibreMap_class::isRotatingNative(JNIEnv* env, jMapLibreMap map)
  -> jboolean {
  return withMapWrapper(env, map, [](auto wrapper) {
    return static_cast<jboolean>(wrapper->map->isRotating());
  });
}

auto JNICALL MapLibreMap_class::isScalingNative(JNIEnv* env, jMapLibreMap map)
  -> jboolean {
  return withMapWrapper(env, map, [](auto wrapper) {
    return static_cast<jboolean>(wrapper->map->isScaling());
  });
}

auto JNICALL MapLibreMap_class::isPanningNative(JNIEnv* env, jMapLibreMap map)
  -> jboolean {
  return withMapWrapper(env, map, [](auto wrapper) {
    return static_cast<jboolean>(wrapper->map->isPanning());
  });
}

#pragma mark - Camera

auto JNICALL MapLibreMap_class::getCameraOptions(JNIEnv* env, jMapLibreMap map)
  -> jCameraOptions {
  return withMapWrapper(env, map, [env](auto wrapper) {
    auto opts = wrapper->map->getCameraOptions();
    return maplibre_jni::convertCameraOptions(env, opts);
  });
}

void JNICALL MapLibreMap_class::jumpTo(
  JNIEnv* env, jMapLibreMap map, jCameraOptions cameraOptions
) {
  withMapWrapper(env, map, [env, cameraOptions](auto wrapper) {
    auto opts = maplibre_jni::convertCameraOptions(env, cameraOptions);
    wrapper->map->jumpTo(opts);
  });
}

void JNICALL MapLibreMap_class::easeTo(
  JNIEnv* env, jMapLibreMap map, jCameraOptions cameraOptions, jint duration
) {
  withMapWrapper(env, map, [env, cameraOptions, duration](auto wrapper) {
    auto opts = maplibre_jni::convertCameraOptions(env, cameraOptions);
    wrapper->map->easeTo(
      opts, mbgl::AnimationOptions{
              static_cast<mbgl::Duration>(std::chrono::milliseconds(duration))
            }
    );
  });
}

void JNICALL MapLibreMap_class::flyTo(
  JNIEnv* env, jMapLibreMap map, jCameraOptions cameraOptions, jint duration
) {
  withMapWrapper(env, map, [env, cameraOptions, duration](auto wrapper) {
    auto opts = maplibre_jni::convertCameraOptions(env, cameraOptions);
    wrapper->map->flyTo(
      opts, mbgl::AnimationOptions{
              static_cast<mbgl::Duration>(std::chrono::milliseconds(duration))
            }
    );
  });
}

void JNICALL MapLibreMap_class::moveBy(
  JNIEnv* env, jMapLibreMap map, jScreenCoordinate screenCoordinate
) {
  withMapWrapper(env, map, [env, screenCoordinate](auto wrapper) {
    auto coord = maplibre_jni::convertScreenCoordinate(env, screenCoordinate);
    wrapper->map->moveBy(coord);
  });
}

void JNICALL MapLibreMap_class::scaleBy(
  JNIEnv* env, jMapLibreMap map, jdouble scale, jScreenCoordinate anchor
) {
  withMapWrapper(env, map, [env, scale, anchor](auto wrapper) {
    auto anchorCoord = maplibre_jni::convertScreenCoordinate(env, anchor);
    wrapper->map->scaleBy(scale, anchorCoord);
  });
}

void JNICALL
MapLibreMap_class::pitchBy(JNIEnv* env, jMapLibreMap map, jdouble pitch) {
  withMapWrapper(env, map, [pitch](auto wrapper) {
    wrapper->map->pitchBy(pitch);
  });
}

void JNICALL MapLibreMap_class::rotateBy(
  JNIEnv* env, jMapLibreMap map, jScreenCoordinate first,
  jScreenCoordinate second
) {
  withMapWrapper(env, map, [env, first, second](auto wrapper) {
    auto firstCoord = maplibre_jni::convertScreenCoordinate(env, first);
    auto secondCoord = maplibre_jni::convertScreenCoordinate(env, second);
    wrapper->map->rotateBy(firstCoord, secondCoord);
  });
}

auto JNICALL MapLibreMap_class::cameraForLatLngBounds(
  JNIEnv* env, jMapLibreMap map, jLatLngBounds bounds, jEdgeInsets padding,
  jDouble bearing, jDouble pitch
) -> jCameraOptions {
  return withMapWrapper(
    env, map, [env, bounds, padding, bearing, pitch](auto wrapper) {
      auto cppBounds = maplibre_jni::convertLatLngBounds(env, bounds);
      auto cppPadding = maplibre_jni::convertEdgeInsets(env, padding);

      std::optional<double> cppBearing = std::nullopt;
      if (bearing != nullptr) {
        cppBearing =
          java_classes::get<Double_class>().doubleValue(env, bearing);
      }

      std::optional<double> cppPitch = std::nullopt;
      if (pitch != nullptr) {
        cppPitch = java_classes::get<Double_class>().doubleValue(env, pitch);
      }

      auto opts = wrapper->map->cameraForLatLngBounds(
        cppBounds, cppPadding, cppBearing, cppPitch
      );
      return maplibre_jni::convertCameraOptions(env, opts);
    }
  );
}

auto JNICALL MapLibreMap_class::latLngBoundsForCamera(
  JNIEnv* env, jMapLibreMap map, jCameraOptions camera
) -> jLatLngBounds {
  return withMapWrapper(env, map, [env, camera](auto wrapper) {
    auto cppCamera = maplibre_jni::convertCameraOptions(env, camera);
    auto bounds = wrapper->map->latLngBoundsForCamera(cppCamera);
    return maplibre_jni::convertLatLngBounds(env, bounds);
  });
}

auto JNICALL MapLibreMap_class::latLngBoundsForCameraUnwrapped(
  JNIEnv* env, jMapLibreMap map, jCameraOptions camera
) -> jLatLngBounds {
  return withMapWrapper(env, map, [env, camera](auto wrapper) {
    auto cppCamera = maplibre_jni::convertCameraOptions(env, camera);
    auto bounds = wrapper->map->latLngBoundsForCameraUnwrapped(cppCamera);
    return maplibre_jni::convertLatLngBounds(env, bounds);
  });
}

// TODO: wrap std::vector<LatLng>
// CameraOptions cameraForLatLngs(const std::vector<LatLng>&,
//   const EdgeInsets&,
//   const std::optional<double>& bearing = std::nullopt,
//   const std::optional<double>& pitch = std::nullopt) const;

// TODO: wrap Geometry<>
// CameraOptions cameraForGeometry(const Geometry<double>&,
//   const EdgeInsets&,
//   const std::optional<double>& bearing = std::nullopt,
//   const std::optional<double>& pitch = std::nullopt) const;

#pragma mark - Bounds

void JNICALL MapLibreMap_class::setBoundsNative(
  JNIEnv* env, jMapLibreMap map, jBoundOptions boundOptions
) {
  withMapWrapper(env, map, [env, boundOptions](auto wrapper) {
    auto opts = maplibre_jni::convertBoundOptions(env, boundOptions);
    wrapper->map->setBounds(opts);
  });
}

auto JNICALL MapLibreMap_class::getBoundsNative(JNIEnv* env, jMapLibreMap map)
  -> jBoundOptions {
  return withMapWrapper(env, map, [env](auto wrapper) {
    auto opts = wrapper->map->getBounds();
    return maplibre_jni::convertBoundOptions(env, opts);
  });
}

#pragma mark - Map Options

void JNICALL MapLibreMap_class::setNorthOrientationNative(
  JNIEnv* env, jMapLibreMap map, jNorthOrientation value
) {
  withMapWrapper(env, map, [env, value](auto wrapper) {
    jint nativeValue =
      java_classes::get<NorthOrientation_class>().getNativeValue(env, value);
    wrapper->map->setNorthOrientation(
      static_cast<mbgl::NorthOrientation>(nativeValue)
    );
  });
}

void JNICALL MapLibreMap_class::setConstrainModeNative(
  JNIEnv* env, jMapLibreMap map, jConstrainMode value
) {
  withMapWrapper(env, map, [env, value](auto wrapper) {
    jint nativeValue =
      java_classes::get<ConstrainMode_class>().getNativeValue(env, value);
    wrapper->map->setConstrainMode(
      static_cast<mbgl::ConstrainMode>(nativeValue)
    );
  });
}

void JNICALL MapLibreMap_class::setViewportModeNative(
  JNIEnv* env, jMapLibreMap map, jViewportMode value
) {
  withMapWrapper(env, map, [env, value](auto wrapper) {
    jint nativeValue =
      java_classes::get<ViewportMode_class>().getNativeValue(env, value);
    wrapper->map->setViewportMode(static_cast<mbgl::ViewportMode>(nativeValue));
  });
}

void JNICALL
MapLibreMap_class::setSize(JNIEnv* env, jMapLibreMap map, jSize size) {
  withMapWrapper(env, map, [env, size](auto wrapper) {
    auto cSize = maplibre_jni::convertSize(env, size);
    if (cSize.width > 0 && cSize.height > 0) wrapper->map->setSize(cSize);
  });
}

auto JNICALL
MapLibreMap_class::getMapOptionsNative(JNIEnv* env, jMapLibreMap map)
  -> jMapOptions {
  return withMapWrapper(env, map, [env](auto wrapper) {
    const mbgl::MapOptions opts = wrapper->map->getMapOptions();
    return maplibre_jni::convertMapOptions(env, opts);
  });
}

#pragma mark - Projection Mode

// TODO: wrap ProjectionMode
// void setProjectionMode(const ProjectionMode&);
// ProjectionMode getProjectionMode() const;

#pragma mark - Projection

auto JNICALL
MapLibreMap_class::pixelForLatLng(JNIEnv* env, jMapLibreMap map, jLatLng latLng)
  -> jScreenCoordinate {
  return withMapWrapper(env, map, [env, latLng](auto wrapper) {
    auto cLatLng = maplibre_jni::convertLatLng(env, latLng);
    return maplibre_jni::convertScreenCoordinate(
      env, wrapper->map->pixelForLatLng(cLatLng)
    );
  });
}

auto JNICALL MapLibreMap_class::latLngForPixel(
  JNIEnv* env, jMapLibreMap map, jScreenCoordinate pixel
) -> jLatLng {
  return withMapWrapper(env, map, [env, pixel](auto wrapper) {
    auto cPixel = maplibre_jni::convertScreenCoordinate(env, pixel);
    return maplibre_jni::convertLatLng(
      env, wrapper->map->latLngForPixel(cPixel)
    );
  });
}

// TODO: wrap std::vector<LatLng>
// std::vector<ScreenCoordinate> pixelsForLatLngs(const std::vector<LatLng>&)
// const; std::vector<LatLng> latLngsForPixels(const
//   std::vector<ScreenCoordinate>&) const;

#pragma mark - Transform

// TODO: wrap TransformState
// TransformState getTransfromState() const;

#pragma mark - Annotations

// TODO: wrap style::Image, Annotation, AnnotationID
// void addAnnotationImage(std::unique_ptr<style::Image>);
// void removeAnnotationImage(const std::string&);
// double getTopOffsetPixelsForAnnotationImage(const std::string&);
// AnnotationID addAnnotation(const Annotation&);
// void updateAnnotation(AnnotationID, const Annotation&);
// void removeAnnotation(AnnotationID);

#pragma mark - Tile prefetching

void JNICALL MapLibreMap_class::setPrefetchZoomDeltaNative(
  JNIEnv* env, jMapLibreMap map, jbyte delta
) {
  withMapWrapper(env, map, [delta](auto wrapper) {
    wrapper->map->setPrefetchZoomDelta(static_cast<uint8_t>(delta));
  });
}

auto JNICALL
MapLibreMap_class::getPrefetchZoomDeltaNative(JNIEnv* env, jMapLibreMap map)
  -> jbyte {
  return withMapWrapper(env, map, [](auto wrapper) {
    return static_cast<jbyte>(wrapper->map->getPrefetchZoomDelta());
  });
}

#pragma mark - Debug

void JNICALL MapLibreMap_class::setDebugNative(
  JNIEnv* env, jMapLibreMap map, jint debugOptions
) {
  withMapWrapper(env, map, [debugOptions](auto wrapper) {
    wrapper->map->setDebug(static_cast<mbgl::MapDebugOptions>(debugOptions));
  });
}

auto JNICALL MapLibreMap_class::getDebugNative(JNIEnv* env, jMapLibreMap map)
  -> jint {
  return withMapWrapper(env, map, [](auto wrapper) {
    return static_cast<jint>(wrapper->map->getDebug());
  });
}

auto JNICALL MapLibreMap_class::isRenderingStatsViewEnabledNative(
  JNIEnv* env, jMapLibreMap map
) -> jboolean {
  return withMapWrapper(env, map, [](auto wrapper) {
    return static_cast<jboolean>(wrapper->map->isRenderingStatsViewEnabled());
  });
}

void JNICALL MapLibreMap_class::enableRenderingStatsViewNative(
  JNIEnv* env, jMapLibreMap map, jboolean enabled
) {
  withMapWrapper(env, map, [enabled](auto wrapper) {
    wrapper->map->enableRenderingStatsView(enabled != JNI_FALSE);
  });
}

auto JNICALL
MapLibreMap_class::isFullyLoadedNative(JNIEnv* env, jMapLibreMap map)
  -> jboolean {
  return withMapWrapper(env, map, [](auto wrapper) {
    return static_cast<jboolean>(wrapper->map->isFullyLoaded());
  });
}

void JNICALL MapLibreMap_class::dumpDebugLogs(JNIEnv* env, jMapLibreMap map) {
  withMapWrapper(env, map, [](auto wrapper) { wrapper->map->dumpDebugLogs(); });
}

#pragma mark - Free Camera

// TODO: wrap FreeCameraOptions
// void setFreeCameraOptions(const FreeCameraOptions& camera);
// FreeCameraOptions getFreeCameraOptions() const;

#pragma mark - Tile LOD controls

void JNICALL MapLibreMap_class::setTileLodMinRadiusNative(
  JNIEnv* env, jMapLibreMap map, jdouble value
) {
  withMapWrapper(env, map, [value](auto wrapper) {
    wrapper->map->setTileLodMinRadius(value);
  });
}

auto JNICALL
MapLibreMap_class::getTileLodMinRadiusNative(JNIEnv* env, jMapLibreMap map)
  -> jdouble {
  return withMapWrapper(env, map, [](auto wrapper) {
    return wrapper->map->getTileLodMinRadius();
  });
}

void JNICALL MapLibreMap_class::setTileLodScaleNative(
  JNIEnv* env, jMapLibreMap map, jdouble value
) {
  withMapWrapper(env, map, [value](auto wrapper) {
    wrapper->map->setTileLodScale(value);
  });
}

auto JNICALL
MapLibreMap_class::getTileLodScaleNative(JNIEnv* env, jMapLibreMap map)
  -> jdouble {
  return withMapWrapper(env, map, [](auto wrapper) {
    return wrapper->map->getTileLodScale();
  });
}

void JNICALL MapLibreMap_class::setTileLodPitchThresholdNative(
  JNIEnv* env, jMapLibreMap map, jdouble value
) {
  withMapWrapper(env, map, [value](auto wrapper) {
    wrapper->map->setTileLodPitchThreshold(value);
  });
}

auto JNICALL
MapLibreMap_class::getTileLodPitchThresholdNative(JNIEnv* env, jMapLibreMap map)
  -> jdouble {
  return withMapWrapper(env, map, [](auto wrapper) {
    return wrapper->map->getTileLodPitchThreshold();
  });
}

void JNICALL MapLibreMap_class::setTileLodZoomShiftNative(
  JNIEnv* env, jMapLibreMap map, jdouble value
) {
  withMapWrapper(env, map, [value](auto wrapper) {
    wrapper->map->setTileLodZoomShift(value);
  });
}

auto JNICALL
MapLibreMap_class::getTileLodZoomShiftNative(JNIEnv* env, jMapLibreMap map)
  -> jdouble {
  return withMapWrapper(env, map, [](auto wrapper) {
    return wrapper->map->getTileLodZoomShift();
  });
}

#pragma mark - Other

// TODO: wrap ClientOptions
// ClientOptions getClientOptions() const;

// TODO: wrap ActionJournal
// const std::unique_ptr<util::ActionJournal>& getActionJournal();

#pragma mark - Allocation

auto JNICALL MapLibreMap_class::nativeInit(
  JNIEnv* env, jclass /*unused*/, jlong frontendPointer,
  jMapObserver observerObj, jMapOptions optionsObj,
  jResourceOptions resourceOptionsObj, jClientOptions clientOptionsObj
) -> jlong {
  try {
    // NOLINTNEXTLINE(cppcoreguidelines-pro-type-reinterpret-cast)
    auto* renderer = reinterpret_cast<mbgl::RendererFrontend*>(frontendPointer);
    auto observer = std::make_unique<maplibre_jni::JniMapObserver>(observerObj);
    mbgl::MapOptions mapOptions =
      maplibre_jni::convertMapOptions(env, optionsObj);
    mbgl::ResourceOptions resourceOptions =
      maplibre_jni::convertResourceOptions(env, resourceOptionsObj);
    mbgl::ClientOptions clientOptions =
      maplibre_jni::convertClientOptions(env, clientOptionsObj);
    auto map = std::make_unique<mbgl::Map>(
      *renderer, *observer, mapOptions, resourceOptions, clientOptions
    );

    // Get network file source for HTTP downloads
    std::shared_ptr<mbgl::FileSource> networkFileSource =
      mbgl::FileSourceManager::get()->getFileSource(
        mbgl::FileSourceType::Network, resourceOptions, clientOptions
      );

    // Get resource loader for request management
    std::shared_ptr<mbgl::FileSource> resourceLoader =
      mbgl::FileSourceManager::get()->getFileSource(
        mbgl::FileSourceType::ResourceLoader, resourceOptions, clientOptions
      );

    // Get database file source for caching
    std::shared_ptr<mbgl::FileSource> databaseFileSource =
      mbgl::FileSourceManager::get()->getFileSource(
        mbgl::FileSourceType::Database, resourceOptions, clientOptions
      );

    // NOLINTNEXTLINE(cppcoreguidelines-pro-type-reinterpret-cast)
    return reinterpret_cast<jlong>(
      new MapWrapper(map.release(), observer.release())
    );
  } catch (const std::exception& e) {
    smjni::java_exception::translate(env, e);
    return 0;
  }
}

void JNICALL
MapLibreMap_class::nativeDestroy(JNIEnv* env, jclass /*unused*/, jlong ptr) {
  try {
    // NOLINTNEXTLINE(cppcoreguidelines-pro-type-reinterpret-cast,cppcoreguidelines-owning-memory)
    delete reinterpret_cast<MapWrapper*>(ptr);
  } catch (const std::exception& e) {
    smjni::java_exception::translate(env, e);
  }
}
