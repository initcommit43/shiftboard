// GENERATED CODE - DO NOT MODIFY BY HAND

part of 'serializers.dart';

// **************************************************************************
// BuiltValueGenerator
// **************************************************************************

Serializers _$serializers = (Serializers().toBuilder()
      ..add($ClientShift.serializer)
      ..add(AccountDeletionRequest.serializer)
      ..add(AgencyFeatures.serializer)
      ..add(AgencySettings.serializer)
      ..add(AgencySummary.serializer)
      ..add(AssignedWorker.serializer)
      ..add(AssignmentStatus.serializer)
      ..add(AssignmentSummary.serializer)
      ..add(BroadcastRequest.serializer)
      ..add(BroadcastResult.serializer)
      ..add(CancelCause.serializer)
      ..add(CancelledBy.serializer)
      ..add(Client.serializer)
      ..add(ClientPage.serializer)
      ..add(ClientRequest.serializer)
      ..add(ClientSetupInfo.serializer)
      ..add(ClientSetupRequest.serializer)
      ..add(ClientShiftDetail.serializer)
      ..add(ClientShiftPage.serializer)
      ..add(ClientShiftPeriod.serializer)
      ..add(ClientShiftWorker.serializer)
      ..add(ClientSummary.serializer)
      ..add(ClientType.serializer)
      ..add(ClientUser.serializer)
      ..add(ClientUserInvitation.serializer)
      ..add(ClientUserRequest.serializer)
      ..add(ClientUserStatus.serializer)
      ..add(Conversation.serializer)
      ..add(ConversationChange.serializer)
      ..add(ConversationEvent.serializer)
      ..add(ConversationPage.serializer)
      ..add(ConversationWorker.serializer)
      ..add(CurrentUser.serializer)
      ..add(FieldError.serializer)
      ..add(HoursEntry.serializer)
      ..add(HoursEntryPage.serializer)
      ..add(HoursRequest.serializer)
      ..add(HoursShift.serializer)
      ..add(HoursStatus.serializer)
      ..add(Location.serializer)
      ..add(LocationRequest.serializer)
      ..add(LoginRequest.serializer)
      ..add(Message.serializer)
      ..add(MessagePage.serializer)
      ..add(MessageRequest.serializer)
      ..add(MessageShift.serializer)
      ..add(MessageType.serializer)
      ..add(NotificationSettings.serializer)
      ..add(Ping.serializer)
      ..add(Problem.serializer)
      ..add(PushPlatform.serializer)
      ..add(PushTokenRequest.serializer)
      ..add(Qualification.serializer)
      ..add(QualificationPage.serializer)
      ..add(RefreshTokenRequest.serializer)
      ..add(RemoveAssignmentRequest.serializer)
      ..add(Role.serializer)
      ..add(Shift.serializer)
      ..add(ShiftAssignment.serializer)
      ..add(ShiftAssignmentPage.serializer)
      ..add(ShiftChangeRequest.serializer)
      ..add(ShiftContact.serializer)
      ..add(ShiftPage.serializer)
      ..add(ShiftPeriod.serializer)
      ..add(ShiftRequest.serializer)
      ..add(ShiftStatus.serializer)
      ..add(ShiftTemplate.serializer)
      ..add(ShiftTemplatePage.serializer)
      ..add(ShiftTemplateRequest.serializer)
      ..add(SignupInfo.serializer)
      ..add(StaffRequest.serializer)
      ..add(StaffRequestDecline.serializer)
      ..add(StaffRequestPage.serializer)
      ..add(StaffRequestRequest.serializer)
      ..add(StaffRequestStatus.serializer)
      ..add(SystemEvent.serializer)
      ..add(TokenResponse.serializer)
      ..add(UnreadCount.serializer)
      ..add(WaitlistEntry.serializer)
      ..add(WaitlistEntryPage.serializer)
      ..add(WaitlistPlace.serializer)
      ..add(WorkedHours.serializer)
      ..add(Worker.serializer)
      ..add(WorkerPage.serializer)
      ..add(WorkerProfile.serializer)
      ..add(WorkerShift.serializer)
      ..add(WorkerShiftPage.serializer)
      ..add(WorkerSignupRequest.serializer)
      ..add(WorkerStatus.serializer)
      ..addBuilderFactory(
          const FullType(BuiltList, const [const FullType(Client)]),
          () => ListBuilder<Client>())
      ..addBuilderFactory(
          const FullType(BuiltList, const [const FullType(ClientShift)]),
          () => ListBuilder<ClientShift>())
      ..addBuilderFactory(
          const FullType(BuiltList, const [const FullType(ClientShiftWorker)]),
          () => ListBuilder<ClientShiftWorker>())
      ..addBuilderFactory(
          const FullType(BuiltList, const [const FullType(Conversation)]),
          () => ListBuilder<Conversation>())
      ..addBuilderFactory(
          const FullType(BuiltList, const [const FullType(FieldError)]),
          () => ListBuilder<FieldError>())
      ..addBuilderFactory(
          const FullType(BuiltList, const [const FullType(HoursEntry)]),
          () => ListBuilder<HoursEntry>())
      ..addBuilderFactory(
          const FullType(BuiltList, const [const FullType(Location)]),
          () => ListBuilder<Location>())
      ..addBuilderFactory(
          const FullType(BuiltList, const [const FullType(Message)]),
          () => ListBuilder<Message>())
      ..addBuilderFactory(
          const FullType(BuiltList, const [const FullType(Qualification)]),
          () => ListBuilder<Qualification>())
      ..addBuilderFactory(
          const FullType(BuiltList, const [const FullType(Qualification)]),
          () => ListBuilder<Qualification>())
      ..addBuilderFactory(
          const FullType(BuiltList, const [const FullType(Qualification)]),
          () => ListBuilder<Qualification>())
      ..addBuilderFactory(
          const FullType(BuiltList, const [const FullType(Qualification)]),
          () => ListBuilder<Qualification>())
      ..addBuilderFactory(
          const FullType(BuiltList, const [const FullType(Shift)]),
          () => ListBuilder<Shift>())
      ..addBuilderFactory(
          const FullType(BuiltList, const [const FullType(ShiftAssignment)]),
          () => ListBuilder<ShiftAssignment>())
      ..addBuilderFactory(
          const FullType(BuiltList, const [const FullType(ShiftTemplate)]),
          () => ListBuilder<ShiftTemplate>())
      ..addBuilderFactory(
          const FullType(BuiltList, const [const FullType(StaffRequest)]),
          () => ListBuilder<StaffRequest>())
      ..addBuilderFactory(
          const FullType(BuiltList, const [const FullType(WaitlistEntry)]),
          () => ListBuilder<WaitlistEntry>())
      ..addBuilderFactory(
          const FullType(BuiltList, const [const FullType(Worker)]),
          () => ListBuilder<Worker>())
      ..addBuilderFactory(
          const FullType(BuiltList, const [const FullType(WorkerShift)]),
          () => ListBuilder<WorkerShift>())
      ..addBuilderFactory(
          const FullType(BuiltSet, const [const FullType(String)]),
          () => SetBuilder<String>())
      ..addBuilderFactory(
          const FullType(BuiltSet, const [const FullType(String)]),
          () => SetBuilder<String>())
      ..addBuilderFactory(
          const FullType(BuiltSet, const [const FullType(String)]),
          () => SetBuilder<String>())
      ..addBuilderFactory(
          const FullType(BuiltSet, const [const FullType(String)]),
          () => SetBuilder<String>()))
    .build();

// ignore_for_file: deprecated_member_use_from_same_package,type=lint
