import { useState } from 'react';
import { motion } from 'framer-motion';
import { ArrowRight, CheckCircle2, Sparkles } from 'lucide-react';
import { supabase } from '../lib/supabase';
import { hapticImpact, hapticNotify, NotificationType } from '../lib/capacitor';

const INTEREST_OPTIONS = [
  { id: 'member', label: 'Join local Stalls' },
  { id: 'keeper', label: 'Start a community' },
  { id: 'both', label: 'Both' },
];

export function EarlyAccessSection() {
  const [email, setEmail] = useState('');
  const [interest, setInterest] = useState('both');
  const [status, setStatus] = useState('idle'); // idle | loading | success | duplicate | error
  const [errorMsg, setErrorMsg] = useState('');

  const handleSubmit = async (e) => {
    e.preventDefault();
    const trimmed = email.trim().toLowerCase();

    if (!trimmed || !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(trimmed)) {
      setStatus('error');
      setErrorMsg('Please enter a valid email address.');
      return;
    }

    if (!supabase) {
      setStatus('error');
      setErrorMsg('Waitlist service is not configured yet. Please try again later.');
      return;
    }

    setStatus('loading');
    setErrorMsg('');

    const { error } = await supabase
      .from('early_access')
      .insert([{ email: trimmed, interest }]);

    if (error) {
      if (error.code === '23505') {
        setStatus('duplicate');
        hapticNotify(NotificationType.Warning);
      } else {
        setStatus('error');
        setErrorMsg('Something went wrong. Please try again.');
        hapticNotify(NotificationType.Error);
      }
      return;
    }

    setStatus('success');
    setEmail('');
    hapticNotify(NotificationType.Success);
  };

  return (
    <section id="early-access" className="py-24 sm:py-32 px-5 sm:px-8 border-t border-white/[0.06]">
      <div className="max-w-3xl mx-auto text-center">
        <motion.div
          initial={{ opacity: 0, y: 18 }}
          whileInView={{ opacity: 1, y: 0 }}
          viewport={{ once: true, margin: '-80px' }}
          transition={{ duration: 0.55 }}
        >
          <span className="inline-flex items-center gap-2 px-3 py-1 rounded-full bg-[#FFCC00]/10 border border-[#FFCC00]/20 text-[#FFCC00] text-xs font-medium tracking-wide uppercase mb-6">
            <Sparkles className="w-3.5 h-3.5" />
            Early Access
          </span>

          <h2 className="text-3xl sm:text-5xl font-bold tracking-tight text-white leading-[1.1]">
            Your next community starts here.
          </h2>

          <p className="mt-5 text-base sm:text-lg text-[#A0A0A0] max-w-xl mx-auto leading-relaxed">
            Be among the first to experience a different way to connect.
          </p>
        </motion.div>

        <motion.div
          initial={{ opacity: 0, y: 18 }}
          whileInView={{ opacity: 1, y: 0 }}
          viewport={{ once: true, margin: '-60px' }}
          transition={{ duration: 0.55, delay: 0.1 }}
          className="mt-10 bg-[#1A1A1A] border border-white/[0.08] rounded-2xl p-6 sm:p-8 text-left"
        >
          {status === 'success' || status === 'duplicate' ? (
            <div className="flex flex-col items-center text-center py-6">
              <div className="w-12 h-12 rounded-full bg-[#FFCC00]/15 border border-[#FFCC00]/30 flex items-center justify-center mb-4">
                <CheckCircle2 className="w-6 h-6 text-[#FFCC00]" />
              </div>
              <h3 className="text-xl font-semibold text-white">
                {status === 'duplicate'
                  ? "You're already on the list"
                  : "You're on the Early Access list"}
              </h3>
              <p className="mt-2 text-sm text-[#A0A0A0] max-w-md">
                {status === 'duplicate'
                  ? 'We already have your email reserved for the Chit Chai rollout. Stay tuned.'
                  : 'Thank you for joining. We will reach out as Stalls open up in your area.'}
              </p>
              <button
                type="button"
                onClick={() => setStatus('idle')}
                className="mt-6 text-xs font-medium text-[#FFCC00] hover:underline cursor-pointer"
              >
                Register another email
              </button>
            </div>
          ) : (
            <form onSubmit={handleSubmit} noValidate className="space-y-5">
              <div>
                <label className="block text-xs font-medium uppercase tracking-wider text-[#A0A0A0] mb-2.5">
                  How do you plan to use Chit Chai?
                </label>
                <div className="grid grid-cols-1 sm:grid-cols-3 gap-2.5">
                  {INTEREST_OPTIONS.map((opt) => {
                    const active = interest === opt.id;
                    return (
                      <button
                        key={opt.id}
                        type="button"
                        onClick={() => {
                          setInterest(opt.id);
                          hapticImpact();
                        }}
                        className={`px-3.5 py-2.5 rounded-xl text-sm font-medium border transition-colors cursor-pointer ${
                          active
                            ? 'bg-[#FFCC00]/15 border-[#FFCC00] text-[#FFCC00]'
                            : 'bg-[#0D0D0D] border-white/[0.08] text-[#A0A0A0] hover:text-white hover:border-white/20'
                        }`}
                      >
                        {opt.label}
                      </button>
                    );
                  })}
                </div>
              </div>

              <div className="flex flex-col sm:flex-row gap-3">
                <input
                  type="email"
                  value={email}
                  onChange={(e) => {
                    setEmail(e.target.value);
                    if (status === 'error') setStatus('idle');
                  }}
                  placeholder="you@example.com"
                  aria-label="Email address"
                  required
                  className="flex-1 bg-[#0D0D0D] border border-white/[0.1] rounded-xl px-4 py-3.5 text-sm text-white placeholder-[#A0A0A0]/60 focus:outline-none focus:border-[#FFCC00] transition-colors"
                />
                <button
                  type="submit"
                  disabled={status === 'loading'}
                  className="inline-flex items-center justify-center gap-2 bg-[#FFCC00] hover:bg-[#FFD633] disabled:opacity-60 text-[#0D0D0D] font-semibold text-sm px-6 py-3.5 rounded-xl transition-colors cursor-pointer shrink-0"
                >
                  {status === 'loading' ? 'Joining...' : 'Join the Early Access List'}
                  <ArrowRight className="w-4 h-4" />
                </button>
              </div>

              {status === 'error' && errorMsg && (
                <p className="text-xs text-red-400">{errorMsg}</p>
              )}
            </form>
          )}
        </motion.div>
      </div>
    </section>
  );
}
