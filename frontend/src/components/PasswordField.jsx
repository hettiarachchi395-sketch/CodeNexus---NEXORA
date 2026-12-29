
import { useState } from 'react';
import { Eye, EyeOff } from 'lucide-react';
import './PasswordField.css';

export default function PasswordField({
  className = '',
  wrapperClassName = '',
  ...props
}) {

  const [visible, setVisible] = useState(false);

  return (
    <div className={`password-field ${wrapperClassName}`}>

      <input
        {...props}
        type={visible ? 'text' : 'password'}
        className={`password-field-input ${className}`}
      />

      <button
        type="button"
        className="password-toggle"
        onClick={() => setVisible((current) => !current)}
        aria-label={visible ? 'Hide password' : 'Show password'}
        disabled={props.disabled}
      >
        {visible
          ? <EyeOff size={18} aria-hidden="true" />
          : <Eye size={18} aria-hidden="true" />}
      </button>

    </div>
  );
}
