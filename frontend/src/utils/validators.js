import { ALLOWED_IMAGE_TYPES, MAX_IMAGE_SIZE_BYTES } from '../constants/domain.js';

export function isValidEmail(email) {
  return /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(String(email || '').trim());
}

export function validatePassword(password) {
  const value = String(password || '');
  if (value.length < 8) {
    return 'Password must be at least 8 characters long.';
  }
  if (!/[A-Z]/.test(value) || !/[a-z]/.test(value) || !/[0-9]/.test(value)) {
    return 'Password must include uppercase, lowercase, and a number.';
  }
  return null;
}

export function validateImageFile(file) {
  if (!file) return null;
  if (!ALLOWED_IMAGE_TYPES.includes(file.type)) {
    return 'Unsupported image format. Please upload JPG, PNG, or WEBP.';
  }
  if (file.size > MAX_IMAGE_SIZE_BYTES) {
    return 'Image exceeds 2 MB limit. Choose a smaller file.';
  }
  return null;
}

export function validateItemForm(values) {
  const errors = {};
  if (!values.name?.trim() || values.name.trim().length < 2) {
    errors.name = 'Item name must be at least 2 characters.';
  }
  if (!values.category) {
    errors.category = 'Please select a category.';
  }
  if (!values.brand?.trim()) {
    errors.brand = 'Brand or issuer is required.';
  }
  if (!values.model?.trim()) {
    errors.model = 'Model or document type is required.';
  }
  if (!values.description?.trim() || values.description.trim().length < 10) {
    errors.description = 'Please enter a brief description (at least 10 characters) without private contact info.';
  }
  return errors;
}

export function validateRecoveryRequestForm(values) {
  const errors = {};
  if (!values.finderName?.trim() || values.finderName.trim().length < 2) {
    errors.finderName = 'Please enter your name or alias.';
  }
  if (!values.finderContact?.trim() || values.finderContact.trim().length < 5) {
    errors.finderContact = 'Please provide a way for the owner to reply (email, phone, or safe pickup note).';
  }
  if (!values.foundLocation?.trim() || values.foundLocation.trim().length < 3) {
    errors.foundLocation = 'Please specify where the item was found.';
  }
  if (!values.message?.trim() || values.message.trim().length < 10) {
    errors.message = 'Please add a short message (at least 10 characters) about the item condition or handoff.';
  }
  return errors;
}
