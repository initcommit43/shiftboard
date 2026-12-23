import 'dart:io';

import 'package:dio/dio.dart';
import 'package:flutter/cupertino.dart' show CupertinoIcons;
import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../../core/api/api_error.dart';
import '../../../core/l10n/l10n.dart';
import '../../../core/theme/app_theme.dart';
import '../../../core/theme/tokens.dart';
import '../../../core/widgets/app_alert.dart';
import '../../../core/widgets/app_button.dart';
import '../../../core/widgets/app_text_field.dart';
import '../../../core/widgets/form_page.dart';
import '../../auth/data/session.dart';

/// Says what deleting the account means and does it once the worker has
/// confirmed with their password.
class DeleteAccountScreen extends ConsumerStatefulWidget {
  const DeleteAccountScreen({super.key});

  @override
  ConsumerState<DeleteAccountScreen> createState() =>
      _DeleteAccountScreenState();
}

class _DeleteAccountScreenState extends ConsumerState<DeleteAccountScreen> {
  final _formKey = GlobalKey<FormState>();
  final _password = TextEditingController();

  bool _submitting = false;
  ApiError? _error;

  @override
  void dispose() {
    _password.dispose();
    super.dispose();
  }

  Future<void> _submit() async {
    if (_submitting || !_formKey.currentState!.validate()) return;
    FocusScope.of(context).unfocus();
    setState(() {
      _submitting = true;
      _error = null;
    });

    // This screen is gone by the time the deletion went through.
    final messenger = ScaffoldMessenger.of(context);
    final done = context.l10n.deleteAccountDone;
    try {
      await ref
          .read(sessionProvider.notifier)
          .deleteAccount(password: _password.text);
      messenger.showSnackBar(SnackBar(content: Text(done)));
    } on DioException catch (error) {
      if (mounted) setState(() => _error = ApiError.from(error));
    } finally {
      if (mounted) setState(() => _submitting = false);
    }
  }

  String _message(ApiError error, String agency) {
    final l10n = context.l10n;
    if (error.code == ApiErrorCode.hoursNotApproved) {
      return l10n.deleteAccountErrorHours(agency);
    }
    if (error.status == HttpStatus.tooManyRequests) {
      return l10n.deleteAccountErrorTooManyAttempts;
    }
    return error.message(l10n);
  }

  @override
  Widget build(BuildContext context) {
    final colors = context.colors;
    final l10n = context.l10n;
    final agency = ref.watch(currentUserProvider)?.agency.name;
    // Deleted or logged out; the router is about to leave this screen.
    if (agency == null) return const Scaffold();

    final passwordError = _error?.fieldMessage(l10n, 'password');

    return PopScope(
      canPop: !_submitting,
      child: FormPage(
        action: AppButton(
          label: _submitting
              ? l10n.deleteAccountSubmitting
              : l10n.deleteAccountSubmit,
          variant: AppButtonVariant.danger,
          loading: _submitting,
          onPressed: _submit,
        ),
        children: [
          Semantics(
            header: true,
            child: Text(
              l10n.deleteAccountTitle,
              style: AppTypography.title1.copyWith(color: colors.ink),
            ),
          ),
          const SizedBox(height: AppSpacing.sm),
          Text(
            l10n.deleteAccountMessage,
            style: AppTypography.callout.copyWith(color: colors.inkSecondary),
          ),
          const SizedBox(height: AppSpacing.xl),
          _Consequence(
            icon: CupertinoIcons.trash,
            text: l10n.deleteAccountLosesData(agency),
          ),
          const SizedBox(height: AppSpacing.lg),
          _Consequence(
            icon: CupertinoIcons.calendar_badge_minus,
            text: l10n.deleteAccountLosesShifts,
          ),
          const SizedBox(height: AppSpacing.lg),
          _Consequence(
            icon: CupertinoIcons.clock,
            text: l10n.deleteAccountKeepsHistory(agency),
          ),
          const SizedBox(height: AppSpacing.xxl),
          if (_error case final error? when passwordError == null) ...[
            AppAlert(text: _message(error, agency)),
            const SizedBox(height: AppSpacing.lg),
          ],
          Form(
            key: _formKey,
            child: AppTextField(
              label: l10n.deleteAccountPasswordLabel,
              hint: l10n.loginPasswordHint,
              controller: _password,
              enabled: !_submitting,
              validator: (value) =>
                  value == null || value.isEmpty ? l10n.fieldRequired : null,
              errorText: passwordError,
              // A rejected password blocks the form until it is changed.
              onChanged: (_) {
                if (passwordError != null) setState(() => _error = null);
              },
              obscure: true,
              textInputAction: TextInputAction.done,
              onSubmitted: (_) => _submit(),
              autofillHints: const [AutofillHints.password],
              maxLength: 128,
            ),
          ),
        ],
      ),
    );
  }
}

class _Consequence extends StatelessWidget {
  const _Consequence({required this.icon, required this.text});

  final IconData icon;
  final String text;

  @override
  Widget build(BuildContext context) {
    final colors = context.colors;

    return Row(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Icon(icon, size: AppSize.iconMd, color: colors.ink),
        const SizedBox(width: AppSpacing.md),
        Expanded(
          child: Text(
            text,
            style: AppTypography.body.copyWith(color: colors.ink),
          ),
        ),
      ],
    );
  }
}
