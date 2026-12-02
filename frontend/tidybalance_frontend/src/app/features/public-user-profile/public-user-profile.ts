import { Component, inject, input, linkedSignal, OnInit, signal } from '@angular/core';
import { finalize } from 'rxjs';
import { FormGroup, FormControl, ReactiveFormsModule, Validators } from '@angular/forms';
import { DatePipe } from '@angular/common';
import { Router } from '@angular/router';
import { UserStateService } from '../auth/user-state.service';
import { PublicUserProfileModel } from './public-user-profile.model';
import { AppRoutesPagesEnum } from '../../app.routes-pages.enum';

import {
  TuiButton,
  TuiDialog,
  TuiIcon,
  TuiTitle,
  TuiDataList,
  TuiDropdown,
  TuiError,
} from '@taiga-ui/core';
import { TuiCardLarge, TuiHeader } from '@taiga-ui/layout';
import { Title } from '@angular/platform-browser';
import { TuiAvatar, TuiFiles, TuiButtonLoading } from '@taiga-ui/kit';
import { PublicUserProfileService } from './public-user-profile.service';
import { toSignal } from '@angular/core/rxjs-interop';
import { HttpErrorResponse, HttpStatusCode } from '@angular/common/http';
import { RequestErrorFormInputIdentifier } from '../../app.validation-form-errors';

@Component({
  imports: [
    ReactiveFormsModule,
    DatePipe,
    TuiButton,
    TuiCardLarge,
    TuiHeader,
    TuiTitle,
    TuiAvatar,
    TuiFiles,
    TuiDialog,
    TuiIcon,
    TuiDataList,
    TuiDropdown,
    TuiError,
    TuiButtonLoading,
  ],
  selector: 'app-public-user-profile',
  templateUrl: './public-user-profile.html',
})
export class PublicUserProfile implements OnInit {
  private readonly router = inject(Router);
  private readonly titleService = inject(Title);
  private readonly userState = inject(UserStateService);
  protected readonly publicUserProfileService = inject(PublicUserProfileService);

  protected readonly requestErrorFormInputIdentifier = RequestErrorFormInputIdentifier;

  protected readonly user = this.userState.user;

  protected readonly publicUserProfileInput = input.required<PublicUserProfileModel>({
    alias: 'publicUserProfile',
  });

  protected readonly publicUserProfile = linkedSignal(() => this.publicUserProfileInput());

  protected readonly profilePictureForm = new FormGroup({
    profilePictureFile: new FormControl<File | ''>('', {
      validators: [Validators.required],
      nonNullable: true,
    }),
  });

  protected readonly loadedProfilePictureFile = toSignal(
    this.profilePictureForm.controls.profilePictureFile.valueChanges,
    { initialValue: this.profilePictureForm.controls.profilePictureFile.value },
  );

  protected readonly profilePictureVersion = signal(Date.now());

  protected profilePictureMenuItems = [
    { label: 'Update profile picture', action: () => this.openUpdateProfilePictureDialogBtn() },
    {
      label: 'Remove',
      action: () =>
        this.publicUserProfile().profilePicture !== null
          ? (this.isRemoveProfilePictureDialogOpen = true)
          : null,
    },
  ];

  protected isProfilePictureMenuOpen = false;
  protected isUpdateProfilePictureDialogOpen = false;
  protected isRemoveProfilePictureDialogOpen = false;
  protected isSubmitting = false;

  ngOnInit(): void {
    this.titleService.setTitle(`Profile - ${this.publicUserProfile().nickname}`);
  }

  protected openUpdateProfilePictureDialogBtn(): void {
    this.profilePictureForm.reset();
    this.isUpdateProfilePictureDialogOpen = true;
  }

  protected uploadProfilePicture(): void {
    const profilePicture = this.profilePictureForm.controls.profilePictureFile.value;

    if (this.profilePictureForm.invalid) {
      this.profilePictureForm.markAllAsTouched();
      return;
    }

    if (!profilePicture) return;

    this.isSubmitting = true;

    this.publicUserProfileService
      .updateProfilePicture(profilePicture)
      .pipe(finalize(() => (this.isSubmitting = false)))
      .subscribe({
        next: () => {
          this.isUpdateProfilePictureDialogOpen = false;

          const currentPublicUserProfile = this.publicUserProfile();
          const newFilename = `${currentPublicUserProfile.publicUserId}.webp`;

          this.publicUserProfile.set({
            ...currentPublicUserProfile,
            profilePicture: newFilename,
          });

          this.profilePictureVersion.set(Date.now());

          this.profilePictureForm.reset();
        },
        error: (error: HttpErrorResponse) => {
          if (
            error.status === HttpStatusCode.PayloadTooLarge ||
            error.status === HttpStatusCode.UnsupportedMediaType ||
            error.status === HttpStatusCode.BadRequest
          ) {
            this.profilePictureForm.controls.profilePictureFile.setErrors({
              [this.requestErrorFormInputIdentifier.invalidProfilePicture]: true,
            });
          }
        },
      });
  }

  protected removeProfilePicture(): void {
    this.isSubmitting = true;

    this.publicUserProfileService
      .removeProfilePicture()
      .pipe(finalize(() => (this.isSubmitting = false)))
      .subscribe({
        next: () => {
          const currentPublicUserProfile = this.publicUserProfile();

          this.publicUserProfile.set({
            ...currentPublicUserProfile,
            profilePicture: null,
          });

          this.isRemoveProfilePictureDialogOpen = false;
        },
        error: (err) => {
          console.error('Error removing profile picture:', err);
        },
      });
  }

  protected isOwnPublicProfile(): boolean {
    return true ? this.user()?.publicUserId === this.publicUserProfile().publicUserId : false;
  }

  protected accountSettingsBtn(): void {
    this.router.navigate([AppRoutesPagesEnum.PAGE_ACCOUNT]);
  }

  protected discardSelectedProfilePictureFileInputBtn(): void {
    this.profilePictureForm.controls.profilePictureFile.setValue('');
  }
}
