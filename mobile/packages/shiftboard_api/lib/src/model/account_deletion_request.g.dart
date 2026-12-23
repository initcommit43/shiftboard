// GENERATED CODE - DO NOT MODIFY BY HAND

part of 'account_deletion_request.dart';

// **************************************************************************
// BuiltValueGenerator
// **************************************************************************

class _$AccountDeletionRequest extends AccountDeletionRequest {
  @override
  final String password;

  factory _$AccountDeletionRequest(
          [void Function(AccountDeletionRequestBuilder)? updates]) =>
      (AccountDeletionRequestBuilder()..update(updates))._build();

  _$AccountDeletionRequest._({required this.password}) : super._();
  @override
  AccountDeletionRequest rebuild(
          void Function(AccountDeletionRequestBuilder) updates) =>
      (toBuilder()..update(updates)).build();

  @override
  AccountDeletionRequestBuilder toBuilder() =>
      AccountDeletionRequestBuilder()..replace(this);

  @override
  bool operator ==(Object other) {
    if (identical(other, this)) return true;
    return other is AccountDeletionRequest && password == other.password;
  }

  @override
  int get hashCode {
    var _$hash = 0;
    _$hash = $jc(_$hash, password.hashCode);
    _$hash = $jf(_$hash);
    return _$hash;
  }

  @override
  String toString() {
    return (newBuiltValueToStringHelper(r'AccountDeletionRequest')
          ..add('password', password))
        .toString();
  }
}

class AccountDeletionRequestBuilder
    implements Builder<AccountDeletionRequest, AccountDeletionRequestBuilder> {
  _$AccountDeletionRequest? _$v;

  String? _password;
  String? get password => _$this._password;
  set password(String? password) => _$this._password = password;

  AccountDeletionRequestBuilder() {
    AccountDeletionRequest._defaults(this);
  }

  AccountDeletionRequestBuilder get _$this {
    final $v = _$v;
    if ($v != null) {
      _password = $v.password;
      _$v = null;
    }
    return this;
  }

  @override
  void replace(AccountDeletionRequest other) {
    _$v = other as _$AccountDeletionRequest;
  }

  @override
  void update(void Function(AccountDeletionRequestBuilder)? updates) {
    if (updates != null) updates(this);
  }

  @override
  AccountDeletionRequest build() => _build();

  _$AccountDeletionRequest _build() {
    final _$result = _$v ??
        _$AccountDeletionRequest._(
          password: BuiltValueNullFieldError.checkNotNull(
              password, r'AccountDeletionRequest', 'password'),
        );
    replace(_$result);
    return _$result;
  }
}

// ignore_for_file: deprecated_member_use_from_same_package,type=lint
