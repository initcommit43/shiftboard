// GENERATED CODE - DO NOT MODIFY BY HAND

part of 'client_request.dart';

// **************************************************************************
// BuiltValueGenerator
// **************************************************************************

class _$ClientRequest extends ClientRequest {
  @override
  final String name;

  factory _$ClientRequest([void Function(ClientRequestBuilder)? updates]) =>
      (ClientRequestBuilder()..update(updates))._build();

  _$ClientRequest._({required this.name}) : super._();
  @override
  ClientRequest rebuild(void Function(ClientRequestBuilder) updates) =>
      (toBuilder()..update(updates)).build();

  @override
  ClientRequestBuilder toBuilder() => ClientRequestBuilder()..replace(this);

  @override
  bool operator ==(Object other) {
    if (identical(other, this)) return true;
    return other is ClientRequest && name == other.name;
  }

  @override
  int get hashCode {
    var _$hash = 0;
    _$hash = $jc(_$hash, name.hashCode);
    _$hash = $jf(_$hash);
    return _$hash;
  }

  @override
  String toString() {
    return (newBuiltValueToStringHelper(r'ClientRequest')..add('name', name))
        .toString();
  }
}

class ClientRequestBuilder
    implements Builder<ClientRequest, ClientRequestBuilder> {
  _$ClientRequest? _$v;

  String? _name;
  String? get name => _$this._name;
  set name(String? name) => _$this._name = name;

  ClientRequestBuilder() {
    ClientRequest._defaults(this);
  }

  ClientRequestBuilder get _$this {
    final $v = _$v;
    if ($v != null) {
      _name = $v.name;
      _$v = null;
    }
    return this;
  }

  @override
  void replace(ClientRequest other) {
    _$v = other as _$ClientRequest;
  }

  @override
  void update(void Function(ClientRequestBuilder)? updates) {
    if (updates != null) updates(this);
  }

  @override
  ClientRequest build() => _build();

  _$ClientRequest _build() {
    final _$result = _$v ??
        _$ClientRequest._(
          name: BuiltValueNullFieldError.checkNotNull(
              name, r'ClientRequest', 'name'),
        );
    replace(_$result);
    return _$result;
  }
}

// ignore_for_file: deprecated_member_use_from_same_package,type=lint
