// GENERATED CODE - DO NOT MODIFY BY HAND

part of 'cancel_cause.dart';

// **************************************************************************
// BuiltValueGenerator
// **************************************************************************

const CancelCause _$WORKER = const CancelCause._('WORKER');
const CancelCause _$REMOVED = const CancelCause._('REMOVED');
const CancelCause _$SHIFT_CANCELLED = const CancelCause._('SHIFT_CANCELLED');
const CancelCause _$unknownDefaultOpenApi =
    const CancelCause._('unknownDefaultOpenApi');

CancelCause _$valueOf(String name) {
  switch (name) {
    case 'WORKER':
      return _$WORKER;
    case 'REMOVED':
      return _$REMOVED;
    case 'SHIFT_CANCELLED':
      return _$SHIFT_CANCELLED;
    case 'unknownDefaultOpenApi':
      return _$unknownDefaultOpenApi;
    default:
      return _$unknownDefaultOpenApi;
  }
}

final BuiltSet<CancelCause> _$values =
    BuiltSet<CancelCause>(const <CancelCause>[
  _$WORKER,
  _$REMOVED,
  _$SHIFT_CANCELLED,
  _$unknownDefaultOpenApi,
]);

class _$CancelCauseMeta {
  const _$CancelCauseMeta();
  CancelCause get WORKER => _$WORKER;
  CancelCause get REMOVED => _$REMOVED;
  CancelCause get SHIFT_CANCELLED => _$SHIFT_CANCELLED;
  CancelCause get unknownDefaultOpenApi => _$unknownDefaultOpenApi;
  CancelCause valueOf(String name) => _$valueOf(name);
  BuiltSet<CancelCause> get values => _$values;
}

abstract class _$CancelCauseMixin {
  // ignore: non_constant_identifier_names
  _$CancelCauseMeta get CancelCause => const _$CancelCauseMeta();
}

Serializer<CancelCause> _$cancelCauseSerializer = _$CancelCauseSerializer();

class _$CancelCauseSerializer implements PrimitiveSerializer<CancelCause> {
  static const Map<String, Object> _toWire = const <String, Object>{
    'WORKER': 'WORKER',
    'REMOVED': 'REMOVED',
    'SHIFT_CANCELLED': 'SHIFT_CANCELLED',
    'unknownDefaultOpenApi': 'unknown_default_open_api',
  };
  static const Map<Object, String> _fromWire = const <Object, String>{
    'WORKER': 'WORKER',
    'REMOVED': 'REMOVED',
    'SHIFT_CANCELLED': 'SHIFT_CANCELLED',
    'unknown_default_open_api': 'unknownDefaultOpenApi',
  };

  @override
  final Iterable<Type> types = const <Type>[CancelCause];
  @override
  final String wireName = 'CancelCause';

  @override
  Object serialize(Serializers serializers, CancelCause object,
          {FullType specifiedType = FullType.unspecified}) =>
      _toWire[object.name] ?? object.name;

  @override
  CancelCause deserialize(Serializers serializers, Object serialized,
          {FullType specifiedType = FullType.unspecified}) =>
      CancelCause.valueOf(
          _fromWire[serialized] ?? (serialized is String ? serialized : ''));
}

// ignore_for_file: deprecated_member_use_from_same_package,type=lint
