import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../../core/l10n/l10n.dart';
import '../../../core/theme/app_theme.dart';
import '../../../core/theme/tokens.dart';
import '../../../core/widgets/form_page.dart';
import '../../auth/data/session.dart';
import '../../signup/data/signup_info_provider.dart';
import '../../signup/presentation/signup_screen.dart';

/// How the agency uses a worker's data. What it says has to match what is
/// stored and shown: a new personal field or recipient belongs in here.
class PrivacyScreen extends ConsumerWidget {
  /// For the signed-in worker's agency.
  const PrivacyScreen({super.key}) : signupCode = null;

  /// For the agency behind an invitation, before there is an account.
  const PrivacyScreen.signup({super.key, required String this.signupCode});

  final String? signupCode;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final String agency;
    if (signupCode case final code?) {
      final info = ref.watch(signupInfoProvider(code)).value;
      // Opened by a link: the signup says that it is loading or not valid.
      if (info == null) return SignupScreen(signupCode: code);
      agency = info.agencyName;
    } else {
      final user = ref.watch(currentUserProvider);
      // Logged out; the router is about to leave this screen.
      if (user == null) return const Scaffold();
      agency = user.agency.name;
    }

    final l10n = context.l10n;

    return FormPage(
      children: [
        Semantics(
          header: true,
          child: Text(
            l10n.privacyTitle,
            style: AppTypography.title1.copyWith(color: context.colors.ink),
          ),
        ),
        _Section(
          title: l10n.privacyControllerTitle,
          paragraphs: [
            l10n.privacyController(agency),
            l10n.privacyControllerDetails,
          ],
        ),
        _Section(
          title: l10n.privacyDataTitle,
          paragraphs: [
            l10n.privacyDataProfile(agency),
            l10n.privacyDataLogin,
            l10n.privacyDataShifts,
            l10n.privacyDataHours,
            l10n.privacyDataMessages(agency),
            l10n.privacyDataDevice,
            l10n.privacyDataNetwork,
          ],
        ),
        _Section(
          title: l10n.privacyAccessTitle,
          paragraphs: [
            l10n.privacyAccessAgency(agency),
            l10n.privacyAccessClients,
            l10n.privacyAccessWorkers,
            l10n.privacyAccessPush,
            l10n.privacyAccessContact,
          ],
        ),
        _Section(
          title: l10n.privacyDeletionTitle,
          paragraphs: [
            l10n.privacyRetention(agency),
            l10n.privacyDeletion(agency),
          ],
        ),
        _Section(
          title: l10n.privacyRightsTitle,
          paragraphs: [l10n.privacyRights(agency)],
        ),
      ],
    );
  }
}

class _Section extends StatelessWidget {
  const _Section({required this.title, required this.paragraphs});

  final String title;
  final List<String> paragraphs;

  @override
  Widget build(BuildContext context) {
    final colors = context.colors;

    return Padding(
      padding: const EdgeInsets.only(top: AppSpacing.xxl),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.stretch,
        children: [
          Semantics(
            header: true,
            child: Text(
              title,
              style: AppTypography.title3.copyWith(color: colors.ink),
            ),
          ),
          for (final paragraph in paragraphs)
            Padding(
              padding: const EdgeInsets.only(top: AppSpacing.sm),
              child: Text(
                paragraph,
                style: AppTypography.callout.copyWith(
                  color: colors.inkSecondary,
                ),
              ),
            ),
        ],
      ),
    );
  }
}
