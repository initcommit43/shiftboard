//
// AUTO-GENERATED FILE, DO NOT MODIFY!
//

// ignore_for_file: unused_element
import 'package:built_collection/built_collection.dart';
import 'package:built_value/built_value.dart';
import 'package:built_value/serializer.dart';

part 'cancel_cause.g.dart';

/// Why an assignment was cancelled: `WORKER` when they dropped out, `REMOVED` when the agency took them off the shift, `SHIFT_CANCELLED` when the agency called off the whole shift. Clients show an unknown value as a plain cancellation (ADR 0030).
class CancelCause extends EnumClass {
  @BuiltValueEnumConst(wireName: r'WORKER')
  static const CancelCause WORKER = _$WORKER;
  @BuiltValueEnumConst(wireName: r'REMOVED')
  static const CancelCause REMOVED = _$REMOVED;
  @BuiltValueEnumConst(wireName: r'SHIFT_CANCELLED')
  static const CancelCause SHIFT_CANCELLED = _$SHIFT_CANCELLED;
  @BuiltValueEnumConst(wireName: r'unknown_default_open_api', fallback: true)
  static const CancelCause unknownDefaultOpenApi = _$unknownDefaultOpenApi;

  static Serializer<CancelCause> get serializer => _$cancelCauseSerializer;

  const CancelCause._(String name) : super(name);

  static BuiltSet<CancelCause> get values => _$values;
  static CancelCause valueOf(String name) => _$valueOf(name);
}

/// Optionally, enum_class can generate a mixin to go with your enum for use
/// with Angular. It exposes your enum constants as getters. So, if you mix it
/// in to your Dart component class, the values become available to the
/// corresponding Angular template.
///
/// Trigger mixin generation by writing a line like this one next to your enum.
abstract class CancelCauseMixin = Object with _$CancelCauseMixin;
