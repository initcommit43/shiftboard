//
// AUTO-GENERATED FILE, DO NOT MODIFY!
//

// ignore_for_file: unused_element
import 'package:shiftboard_api/src/model/cancelled_by.dart';
import 'package:shiftboard_api/src/model/assignment_status.dart';
import 'package:shiftboard_api/src/model/cancel_cause.dart';
import 'package:built_value/built_value.dart';
import 'package:built_value/serializer.dart';

part 'assignment_summary.g.dart';

/// A worker's claim on a shift.
///
/// Properties:
/// * [id]
/// * [status]
/// * [claimedAt]
/// * [cancellableUntil] - Until when the worker can drop out in the app. Present while the assignment is pending or confirmed; may already be in the past.
/// * [cancelledBy] - Present when the status is `CANCELLED`.
/// * [cancelCause] - Present when the status is `CANCELLED`.
/// * [checkInFrom] - From when the worker can check in; possible until the shift's end. Present when the agency uses check-in and the assignment is confirmed or completed; clients show check-in and check-out only then.
/// * [checkedInAt] - When the worker checked in.
/// * [checkedOutAt] - When the worker checked out.
/// * [hoursApproved] - The agency approved the hours; checking out is no longer possible.
@BuiltValue()
abstract class AssignmentSummary
    implements Built<AssignmentSummary, AssignmentSummaryBuilder> {
  @BuiltValueField(wireName: r'id')
  String get id;

  @BuiltValueField(wireName: r'status')
  AssignmentStatus get status;
  // enum statusEnum {  PENDING,  CONFIRMED,  REJECTED,  CANCELLED,  COMPLETED,  NO_SHOW,  };

  @BuiltValueField(wireName: r'claimedAt')
  DateTime get claimedAt;

  /// Until when the worker can drop out in the app. Present while the assignment is pending or confirmed; may already be in the past.
  @BuiltValueField(wireName: r'cancellableUntil')
  DateTime? get cancellableUntil;

  /// Present when the status is `CANCELLED`.
  @BuiltValueField(wireName: r'cancelledBy')
  CancelledBy? get cancelledBy;
  // enum cancelledByEnum {  WORKER,  AGENCY,  };

  /// Present when the status is `CANCELLED`.
  @BuiltValueField(wireName: r'cancelCause')
  CancelCause? get cancelCause;
  // enum cancelCauseEnum {  WORKER,  REMOVED,  SHIFT_CANCELLED,  };

  /// From when the worker can check in; possible until the shift's end. Present when the agency uses check-in and the assignment is confirmed or completed; clients show check-in and check-out only then.
  @BuiltValueField(wireName: r'checkInFrom')
  DateTime? get checkInFrom;

  /// When the worker checked in.
  @BuiltValueField(wireName: r'checkedInAt')
  DateTime? get checkedInAt;

  /// When the worker checked out.
  @BuiltValueField(wireName: r'checkedOutAt')
  DateTime? get checkedOutAt;

  /// The agency approved the hours; checking out is no longer possible.
  @BuiltValueField(wireName: r'hoursApproved')
  bool? get hoursApproved;

  AssignmentSummary._();

  factory AssignmentSummary([void updates(AssignmentSummaryBuilder b)]) =
      _$AssignmentSummary;

  @BuiltValueHook(initializeBuilder: true)
  static void _defaults(AssignmentSummaryBuilder b) => b;

  @BuiltValueSerializer(custom: true)
  static Serializer<AssignmentSummary> get serializer =>
      _$AssignmentSummarySerializer();
}

class _$AssignmentSummarySerializer
    implements PrimitiveSerializer<AssignmentSummary> {
  @override
  final Iterable<Type> types = const [AssignmentSummary, _$AssignmentSummary];

  @override
  final String wireName = r'AssignmentSummary';

  Iterable<Object?> _serializeProperties(
    Serializers serializers,
    AssignmentSummary object, {
    FullType specifiedType = FullType.unspecified,
  }) sync* {
    yield r'id';
    yield serializers.serialize(
      object.id,
      specifiedType: const FullType(String),
    );
    yield r'status';
    yield serializers.serialize(
      object.status,
      specifiedType: const FullType(AssignmentStatus),
    );
    yield r'claimedAt';
    yield serializers.serialize(
      object.claimedAt,
      specifiedType: const FullType(DateTime),
    );
    if (object.cancellableUntil != null) {
      yield r'cancellableUntil';
      yield serializers.serialize(
        object.cancellableUntil,
        specifiedType: const FullType(DateTime),
      );
    }
    if (object.cancelledBy != null) {
      yield r'cancelledBy';
      yield serializers.serialize(
        object.cancelledBy,
        specifiedType: const FullType(CancelledBy),
      );
    }
    if (object.cancelCause != null) {
      yield r'cancelCause';
      yield serializers.serialize(
        object.cancelCause,
        specifiedType: const FullType(CancelCause),
      );
    }
    if (object.checkInFrom != null) {
      yield r'checkInFrom';
      yield serializers.serialize(
        object.checkInFrom,
        specifiedType: const FullType(DateTime),
      );
    }
    if (object.checkedInAt != null) {
      yield r'checkedInAt';
      yield serializers.serialize(
        object.checkedInAt,
        specifiedType: const FullType(DateTime),
      );
    }
    if (object.checkedOutAt != null) {
      yield r'checkedOutAt';
      yield serializers.serialize(
        object.checkedOutAt,
        specifiedType: const FullType(DateTime),
      );
    }
    if (object.hoursApproved != null) {
      yield r'hoursApproved';
      yield serializers.serialize(
        object.hoursApproved,
        specifiedType: const FullType(bool),
      );
    }
  }

  @override
  Object serialize(
    Serializers serializers,
    AssignmentSummary object, {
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
    required AssignmentSummaryBuilder result,
    required List<Object?> unhandled,
  }) {
    for (var i = 0; i < serializedList.length; i += 2) {
      final key = serializedList[i] as String;
      final value = serializedList[i + 1];
      switch (key) {
        case r'id':
          final valueDes = serializers.deserialize(
            value,
            specifiedType: const FullType(String),
          ) as String;
          result.id = valueDes;
          break;
        case r'status':
          final valueDes = serializers.deserialize(
            value,
            specifiedType: const FullType(AssignmentStatus),
          ) as AssignmentStatus;
          result.status = valueDes;
          break;
        case r'claimedAt':
          final valueDes = serializers.deserialize(
            value,
            specifiedType: const FullType(DateTime),
          ) as DateTime;
          result.claimedAt = valueDes;
          break;
        case r'cancellableUntil':
          final valueDes = serializers.deserialize(
            value,
            specifiedType: const FullType.nullable(DateTime),
          ) as DateTime?;
          if (valueDes == null) continue;
          result.cancellableUntil = valueDes;
          break;
        case r'cancelledBy':
          final valueDes = serializers.deserialize(
            value,
            specifiedType: const FullType.nullable(CancelledBy),
          ) as CancelledBy?;
          if (valueDes == null) continue;
          result.cancelledBy = valueDes;
          break;
        case r'cancelCause':
          final valueDes = serializers.deserialize(
            value,
            specifiedType: const FullType.nullable(CancelCause),
          ) as CancelCause?;
          if (valueDes == null) continue;
          result.cancelCause = valueDes;
          break;
        case r'checkInFrom':
          final valueDes = serializers.deserialize(
            value,
            specifiedType: const FullType.nullable(DateTime),
          ) as DateTime?;
          if (valueDes == null) continue;
          result.checkInFrom = valueDes;
          break;
        case r'checkedInAt':
          final valueDes = serializers.deserialize(
            value,
            specifiedType: const FullType.nullable(DateTime),
          ) as DateTime?;
          if (valueDes == null) continue;
          result.checkedInAt = valueDes;
          break;
        case r'checkedOutAt':
          final valueDes = serializers.deserialize(
            value,
            specifiedType: const FullType.nullable(DateTime),
          ) as DateTime?;
          if (valueDes == null) continue;
          result.checkedOutAt = valueDes;
          break;
        case r'hoursApproved':
          final valueDes = serializers.deserialize(
            value,
            specifiedType: const FullType.nullable(bool),
          ) as bool?;
          if (valueDes == null) continue;
          result.hoursApproved = valueDes;
          break;
        default:
          unhandled.add(key);
          unhandled.add(value);
          break;
      }
    }
  }

  @override
  AssignmentSummary deserialize(
    Serializers serializers,
    Object serialized, {
    FullType specifiedType = FullType.unspecified,
  }) {
    final result = AssignmentSummaryBuilder();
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
