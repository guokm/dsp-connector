package org.tds.walletservice.tools;

import org.fisco.bcos.sdk.v3.BcosSDK;
import org.fisco.bcos.sdk.v3.client.Client;
import org.fisco.bcos.sdk.v3.config.ConfigOption;
import org.fisco.bcos.sdk.v3.config.model.ConfigProperty;
import org.fisco.bcos.sdk.v3.crypto.keypair.CryptoKeyPair;
import org.fisco.bcos.sdk.v3.transaction.manager.AssembleTransactionProcessor;
import org.fisco.bcos.sdk.v3.transaction.manager.TransactionProcessorFactory;

import java.io.IOException;
import java.math.BigInteger;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class LocalChainContractBootstrap {
    private LocalChainContractBootstrap() {
    }

    public static void main(String[] args) throws Exception {
        var options = parseArgs(args);
        var peer = requireOption(options, "--peer");
        var group = options.getOrDefault("--group", "group0");
        var certPath = requireOption(options, "--cert-path");
        var keyStoreDir = requireOption(options, "--key-store-dir");
        var accountFile = options.getOrDefault("--account-file", "");
        var contractsDir = Path.of(requireOption(options, "--contracts-dir"));
        var output = Path.of(requireOption(options, "--output"));
        var smCrypto = Boolean.parseBoolean(options.getOrDefault("--sm-crypto", "false"));
        var initialSupply = Long.parseLong(options.getOrDefault("--initial-supply", "1000000"));

        validateDirectory(certPath, "cert path");
        validateDirectory(keyStoreDir, "key store dir");
        validateDirectory(contractsDir.toString(), "contracts dir");

        var client = buildClient(peer, certPath, keyStoreDir, accountFile, group, smCrypto);
        var cryptoKeyPair = client.getCryptoSuite().getCryptoKeyPair();
        var processor = TransactionProcessorFactory.createAssembleTransactionProcessor(client, cryptoKeyPair);

        var didRegistryAddress = deploy(processor, contractsDir, "DIDRegistry", List.of());
        var notaryAddress = deploy(processor, contractsDir, "DataContractNotary", List.of());
        var tokenAddress = deploy(processor, contractsDir, "IncentiveToken", List.of(BigInteger.valueOf(initialSupply)));
        var walletSettlementAddress = deploy(processor, contractsDir, "UserWalletSettlement", List.of());

        Files.createDirectories(output.getParent());
        var address = normalizeAddress(cryptoKeyPair.getAddress());
        var publicKeyBase64 = toBase64FromHex(cryptoKeyPair.getHexPublicKey());
        Files.writeString(output, String.join(System.lineSeparator(),
                "TDS_CHAIN_MASTER_ENABLED=true",
                "TDS_BLOCKCHAIN_ENABLED=true",
                "TDS_DID_ENABLED=true",
                "TDS_CONTRACT_ANCHOR_ENABLED=true",
                "TDS_TOKEN_ENABLED=true",
                "TDS_WALLET_CHAIN_ENABLED=true",
                "TDS_DID_CONTRACT_REGISTRY_ADDRESS=" + didRegistryAddress,
                "TDS_BLOCKCHAIN_CONTRACT_NOTARY_ADDRESS=" + notaryAddress,
                "TDS_BLOCKCHAIN_CONTRACT_TOKEN_ADDRESS=" + tokenAddress,
                "TDS_BLOCKCHAIN_CONTRACT_WALLET_SETTLEMENT_ADDRESS=" + walletSettlementAddress,
                "TDS_WALLET_SETTLEMENT_CONTRACT_ADDRESS=" + walletSettlementAddress,
                "TDS_WALLET_TOKEN_CONTRACT_ADDRESS=" + tokenAddress,
                "TDS_CHAIN_ACCOUNT_ADDRESS=" + address,
                "TDS_PROVIDER_DID_PUBLIC_KEY_BASE64=" + publicKeyBase64,
                "TDS_CONSUMER_DID_PUBLIC_KEY_BASE64=" + publicKeyBase64,
                "") );

        System.out.println("Local FISCO BCOS contracts deployed:");
        System.out.println("  DIDRegistry=" + didRegistryAddress);
        System.out.println("  DataContractNotary=" + notaryAddress);
        System.out.println("  IncentiveToken=" + tokenAddress);
        System.out.println("  UserWalletSettlement=" + walletSettlementAddress);
        System.out.println("  accountAddress=" + address);
        System.out.println("  output=" + output);
    }

    private static Client buildClient(String peer, String certPath, String keyStoreDir, String accountFile, String group, boolean smCrypto) throws Exception {
        var property = new ConfigProperty();

        Map<String, Object> network = new HashMap<>();
        network.put("peers", List.of(peer));
        property.setNetwork(network);

        Map<String, Object> account = new HashMap<>();
        account.put("keyStoreDir", keyStoreDir);
        account.put("accountAddress", "");
        account.put("accountFileFormat", "pem");
        account.put("accountFilePath", resolvePemAccountFile(keyStoreDir, accountFile));
        property.setAccount(account);

        Map<String, Object> cryptoMaterial = new HashMap<>();
        cryptoMaterial.put("certPath", certPath);
        cryptoMaterial.put("useSMCrypto", String.valueOf(smCrypto));
        property.setCryptoMaterial(cryptoMaterial);

        var option = new ConfigOption(property);
        var sdk = new BcosSDK(option);
        return sdk.getClient(group);
    }

    private static String deploy(AssembleTransactionProcessor processor, Path contractsDir, String contractName, List<Object> constructorArgs) throws IOException {
        var abi = Files.readString(contractsDir.resolve(contractName + ".abi"));
        var binary = Files.readString(contractsDir.resolve(contractName + ".bin")).trim();
        try {
            var response = processor.deployAndGetResponse(abi, binary, constructorArgs);
            var receipt = response.getTransactionReceipt();
            if (receipt == null || !receipt.isStatusOK()) {
                throw new IllegalStateException("Failed to deploy " + contractName + ": "
                        + (response.getReceiptMessages() == null ? response.getReturnMessage() : response.getReceiptMessages()));
            }
            return normalizeAddress(firstNonBlank(response.getContractAddress(), receipt.getContractAddress()));
        } catch (Exception exception) {
            throw new IllegalStateException("Failed to deploy " + contractName + ": " + exception.getMessage(), exception);
        }
    }

    private static Map<String, String> parseArgs(String[] args) {
        var options = new HashMap<String, String>();
        for (int index = 0; index < args.length; index += 2) {
            if (index + 1 >= args.length) {
                throw new IllegalArgumentException("Missing value for " + args[index]);
            }
            options.put(args[index], args[index + 1]);
        }
        return options;
    }

    private static String requireOption(Map<String, String> options, String key) {
        var value = options.get(key);
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Missing required option: " + key);
        }
        return value;
    }

    private static void validateDirectory(String directory, String label) {
        if (!Files.isDirectory(Path.of(directory))) {
            throw new IllegalArgumentException("Missing " + label + ": " + directory);
        }
    }

    private static String resolvePemAccountFile(String keyStoreDir, String configuredAccountFile) {
        if (configuredAccountFile != null && !configuredAccountFile.isBlank()) {
            var pemFile = Path.of(configuredAccountFile);
            if (!Files.isRegularFile(pemFile)) {
                throw new IllegalArgumentException("Missing configured pem account file: " + pemFile);
            }
            return pemFile.toString();
        }

        for (var candidateName : List.of("chain-account.pem", "account.pem", "node.pem")) {
            var pemFile = Path.of(keyStoreDir, candidateName);
            if (Files.isRegularFile(pemFile)) {
                return pemFile.toString();
            }
        }

        throw new IllegalArgumentException(
                "Missing pem account file in " + keyStoreDir + ", expected one of: chain-account.pem, account.pem, node.pem");
    }

    private static String firstNonBlank(String... values) {
        for (var value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return "";
    }

    private static String normalizeAddress(String rawAddress) {
        if (rawAddress == null || rawAddress.isBlank()) {
            return "";
        }
        return rawAddress.startsWith("0x") ? rawAddress : "0x" + rawAddress;
    }

    private static String toBase64FromHex(String hexValue) {
        if (hexValue == null || hexValue.isBlank()) {
            return "";
        }
        var sanitized = hexValue.startsWith("0x") ? hexValue.substring(2) : hexValue;
        return Base64.getEncoder().encodeToString(hexToBytes(sanitized));
    }

    private static byte[] hexToBytes(String hexValue) {
        var value = hexValue.length() % 2 == 0 ? hexValue : "0" + hexValue;
        var result = new byte[value.length() / 2];
        for (int index = 0; index < value.length(); index += 2) {
            result[index / 2] = (byte) Integer.parseInt(value.substring(index, index + 2), 16);
        }
        return result;
    }
}
