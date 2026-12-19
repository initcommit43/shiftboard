// GENERATED CODE - DO NOT MODIFY BY HAND

part of 'location_request.dart';

// **************************************************************************
// BuiltValueGenerator
// **************************************************************************

class _$LocationRequest extends LocationRequest {
  @override
  final String name;
  @override
  final String address;

  factory _$LocationRequest([void Function(LocationRequestBuilder)? updates]) =>
      (LocationRequestBuilder()..update(updates))._build();

  _$LocationRequest._({required this.name, required this.address}) : super._();
  @override
  LocationRequest rebuild(void Function(LocationRequestBuilder) updates) =>
      (toBuilder()..update(updates)).build();

  @override
  LocationRequestBuilder toBuilder() => LocationRequestBuilder()..replace(this);

  @override
  bool operator ==(Object other) {
    if (identical(other, this)) return true;
    return other is LocationRequest &&
        name == other.name &&
        address == other.address;
  }

  @override
  int get hashCode {
    var _$hash = 0;
    _$hash = $jc(_$hash, name.hashCode);
    _$hash = $jc(_$hash, address.hashCode);
    _$hash = $jf(_$hash);
    return _$hash;
  }

  @override
  String toString() {
    return (newBuiltValueToStringHelper(r'LocationRequest')
          ..add('name', name)
          ..add('address', address))
        .toString();
  }
}

class LocationRequestBuilder
    implements Builder<LocationRequest, LocationRequestBuilder> {
  _$LocationRequest? _$v;

  String? _name;
  String? get name => _$this._name;
  set name(String? name) => _$this._name = name;

  String? _address;
  String? get address => _$this._address;
  set address(String? address) => _$this._address = address;

  LocationRequestBuilder() {
    LocationRequest._defaults(this);
  }

  LocationRequestBuilder get _$this {
    final $v = _$v;
    if ($v != null) {
      _name = $v.name;
      _address = $v.address;
      _$v = null;
    }
    return this;
  }

  @override
  void replace(LocationRequest other) {
    _$v = other as _$LocationRequest;
  }

  @override
  void update(void Function(LocationRequestBuilder)? updates) {
    if (updates != null) updates(this);
  }

  @override
  LocationRequest build() => _build();

  _$LocationRequest _build() {
    final _$result = _$v ??
        _$LocationRequest._(
          name: BuiltValueNullFieldError.checkNotNull(
              name, r'LocationRequest', 'name'),
          address: BuiltValueNullFieldError.checkNotNull(
              address, r'LocationRequest', 'address'),
        );
    replace(_$result);
    return _$result;
  }
}

// ignore_for_file: deprecated_member_use_from_same_package,type=lint
