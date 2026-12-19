//
// AUTO-GENERATED FILE, DO NOT MODIFY!
//

// ignore_for_file: unused_element
import 'package:built_value/built_value.dart';
import 'package:built_value/serializer.dart';

part 'location_request.g.dart';

/// LocationRequest
///
/// Properties:
/// * [name] - Unique within the client.
/// * [address] - Postal address in one line.
@BuiltValue()
abstract class LocationRequest
    implements Built<LocationRequest, LocationRequestBuilder> {
  /// Unique within the client.
  @BuiltValueField(wireName: r'name')
  String get name;

  /// Postal address in one line.
  @BuiltValueField(wireName: r'address')
  String get address;

  LocationRequest._();

  factory LocationRequest([void updates(LocationRequestBuilder b)]) =
      _$LocationRequest;

  @BuiltValueHook(initializeBuilder: true)
  static void _defaults(LocationRequestBuilder b) => b;

  @BuiltValueSerializer(custom: true)
  static Serializer<LocationRequest> get serializer =>
      _$LocationRequestSerializer();
}

class _$LocationRequestSerializer
    implements PrimitiveSerializer<LocationRequest> {
  @override
  final Iterable<Type> types = const [LocationRequest, _$LocationRequest];

  @override
  final String wireName = r'LocationRequest';

  Iterable<Object?> _serializeProperties(
    Serializers serializers,
    LocationRequest object, {
    FullType specifiedType = FullType.unspecified,
  }) sync* {
    yield r'name';
    yield serializers.serialize(
      object.name,
      specifiedType: const FullType(String),
    );
    yield r'address';
    yield serializers.serialize(
      object.address,
      specifiedType: const FullType(String),
    );
  }

  @override
  Object serialize(
    Serializers serializers,
    LocationRequest object, {
    FullType specifiedType = FullType.unspecified,
  }) {
    return _serializeProperties(serializers, object,
            specifiedType: specifiedType)
        .toList();
  }

  void _deserializeProperties(
    Serializers serializers,
    Object serialized, {
    FullType specifiedType = FullType.unspecified,
    required List<Object?> serializedList,
    required LocationRequestBuilder result,
    required List<Object?> unhandled,
  }) {
    for (var i = 0; i < serializedList.length; i += 2) {
      final key = serializedList[i] as String;
      final value = serializedList[i + 1];
      switch (key) {
        case r'name':
          final valueDes = serializers.deserialize(
            value,
            specifiedType: const FullType(String),
          ) as String;
          result.name = valueDes;
          break;
        case r'address':
          final valueDes = serializers.deserialize(
            value,
            specifiedType: const FullType(String),
          ) as String;
          result.address = valueDes;
          break;
        default:
          unhandled.add(key);
          unhandled.add(value);
          break;
      }
    }
  }

  @override
  LocationRequest deserialize(
    Serializers serializers,
    Object serialized, {
    FullType specifiedType = FullType.unspecified,
  }) {
    final result = LocationRequestBuilder();
    final serializedList = (serialized as Iterable<Object?>).toList();
    final unhandled = <Object?>[];
    _deserializeProperties(
      serializers,
      serialized,
      specifiedType: specifiedType,
      serializedList: serializedList,
      unhandled: unhandled,
      result: result,
    );
    return result.build();
  }
}
